/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.attributes;

import ac.rook.core.math.Span;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes.AttributeSnapshot;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// LivingEntity.removeFrost and tryAddFrost, which a client before 1.21.5 runs itself behind its travel. The server says
// that something freezes, and then it may be slowed by all of the frost or by none
public final class Frost {

    private static final Identifier POWDER_SNOW_MODIFIER =
            Identifier.withDefaultNamespace("powder_snow"); // LivingEntity.SPEED_MODIFIER_POWDER_SNOW_ID
    private static final float SLOW_DOWN = -0.05F; // LivingEntity.tryAddFrost, once frozen
    private static final int TICKS_TO_FREEZE = 140; // Entity.getTicksRequiredToFreeze

    private final GameData data;
    private final boolean updatedByClient;
    private final SplitState<Speeds> speeds;
    private final SplitState<Integer> ticksFrozen;
    private boolean wasFrozen;
    private boolean wasOnBlock;
    private int ticksBefore;
    private long changesBefore;

    public Frost(Transactions transactions, GameData data, Protocol protocol, AttributeSnapshot speed) {
        this.data = data;
        this.updatedByClient = protocol.isBefore(Release.V1_21_5);
        this.speeds = transactions.splitState(speeds(speed));
        this.ticksFrozen = transactions.splitState(0);
    }

    public void updateSpeed(AttributeSnapshot sent) {
        if (updatedByClient) {
            speeds.set(speeds(sent));
        }
    }

    public void update(EntityData entityData) {
        Integer ticks = updatedByClient ? entityData.get(Entity.TICKS_FROZEN) : null;
        if (ticks != null) {
            ticksFrozen.set(ticks);
        }
    }

    void thaw() {
        if (updatedByClient) {
            ticksFrozen.set(0);
        }
    }

    // LivingEntity.tryAddFrost slows nobody down above air
    public void tickEnd(boolean onBlock) {
        wasFrozen = updatedByClient && mayBeFrozen();
        wasOnBlock = onBlock;
        ticksBefore = minTicksFrozen();
        changesBefore = speeds.changes();
    }

    private boolean mayBeFrozen() {
        return ticksFrozen.any(ticks -> ticks > 0) || speeds.any(Speeds::frozenOnServer);
    }

    // ClientPacketListener.handleUpdateAttributes replaces the client's own modifier until its next travel
    public void applyTo(Span movementSpeed) {
        if (!wasFrozen && !(updatedByClient && mayBeFrozen())) {
            return;
        }
        boolean updated = !speeds.newestConfirmed() || speeds.changes() != changesBefore;
        double minFrozen = wasOnBlock ? percentFrozen(Math.min(ticksBefore, minTicksFrozen())) : 0.0;
        movementSpeed.clear();
        for (int index = 0; index < speeds.possibleCount(); index++) {
            Speeds each = speeds.possible(index);
            movementSpeed.include(each.frozen()).include(each.at(minFrozen));
            if (updated) {
                movementSpeed.include(each.sent());
            }
        }
    }

    private int minTicksFrozen() {
        int min = TICKS_TO_FREEZE;
        for (int index = 0; index < ticksFrozen.possibleCount(); index++) {
            min = Math.min(min, ticksFrozen.possible(index));
        }
        return min;
    }

    // Entity.getPercentFrozen
    private static double percentFrozen(int ticks) {
        return (double) ticks / TICKS_TO_FREEZE;
    }

    private Speeds speeds(AttributeSnapshot sent) {
        AttributeSnapshot thawed = sent.without(POWDER_SNOW_MODIFIER);
        List<AttributeModifier> modifiers = new ArrayList<>(thawed.modifiers());
        modifiers.add(new AttributeModifier(POWDER_SNOW_MODIFIER, SLOW_DOWN, AttributeModifier.Operation.ADD_VALUE));
        return new Speeds(value(thawed.withModifiers(modifiers)), value(thawed), value(sent), !thawed.equals(sent));
    }

    private double value(AttributeSnapshot speed) {
        return Objects.requireNonNullElse(data.attributeRanges().value(speed), speed.base());
    }

    private record Speeds(double frozen, double thawed, double sent, boolean frozenOnServer) {

        double at(double percentFrozen) {
            return thawed + (frozen - thawed) * percentFrozen;
        }
    }
}
