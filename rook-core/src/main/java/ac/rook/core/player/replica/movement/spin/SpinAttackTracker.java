/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.spin;

import ac.rook.core.math.Span;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;
import ac.rook.protocol.world.entity.data.field.living.LivingEntityFlag;

import java.util.Set;

public final class SpinAttackTracker {

    private static final int TICKS_TO_CHARGE = 10; // TridentItem.releaseUsing
    private static final long NOT_STARTED = Long.MIN_VALUE;

    private final RookPlayer player;
    private final SpinAttack spinAttack;
    private final UsingItem usingItem;
    private final ClientTicks ticks;
    private final RiptideStrength riptideStrength;
    private final boolean releasesUseItem;
    private final Span usedStrength = new Span().clear();
    private long useStartedIn = NOT_STARTED;
    private boolean newestSpinning;

    public SpinAttackTracker(RookPlayer player) {
        this.player = player;
        this.spinAttack = player.spinAttack();
        this.usingItem = player.inventory().usingItem();
        this.ticks = player.ticks();
        this.riptideStrength = new RiptideStrength(player.user());
        this.releasesUseItem = !player.user().protocol().isAtLeast(Release.V1_21_5);
    }

    public void useItem() {
        useStartedIn = tickInProgress();
    }

    public void playerAction(PlayerAction packet) {
        if (PlayerAction.Action.RELEASE_USE_ITEM.equals(packet.action())) {
            releaseUsingItem();
        }
    }

    // LivingEntity.updatingUsingItem
    public void tickEnd() {
        if (releasesUseItem) {
            usedStrength.clear();
            includeHandInUse(usedStrength);
        }
    }

    public void setEntityData(SetEntityData packet, AfterContext context) {
        if (!player.isOwn(packet.entityId(), context)) {
            return;
        }
        Set<LivingEntityFlag> flags = packet.entityData(EntityType.PLAYER).get(LivingEntity.LIVING_ENTITY_FLAGS);
        if (flags != null) {
            setAutoSpinAttack(flags.contains(LivingEntityFlag.SPIN_ATTACK));
        }
    }

    public void login(AfterContext context) {
        if (!context.cancelled()) {
            newPlayer();
        }
    }

    public void respawn(Respawn packet, AfterContext context) {
        if (!context.cancelled() && !packet.dataToKeep().contains(Respawn.DataToKeep.KEEP_ENTITY_DATA)) {
            newPlayer();
        }
    }

    private void releaseUsingItem() {
        Span strengths = new Span().clear();
        includeHandInUse(strengths);
        // LivingEntity.releaseUsingItem launches the item in use, also after its hand got another one
        strengths.include(usedStrength);
        double min = strengths.isEmpty() ? 0.0 : strengths.min();
        double max = strengths.isEmpty() ? 0.0 : strengths.max();
        spinAttack.lastRelease(new RiptideRelease(tickInProgress(), min, max, charged()));
    }

    private void includeHandInUse(Span strengths) {
        for (int index = 0; index < usingItem.possibleCount(); index++) {
            SlotContents hand = usingItem.handInUse(index);
            if (hand != null) {
                riptideStrength.include(hand, strengths);
            }
        }
    }

    private TriState charged() {
        if (useStartedIn == NOT_STARTED) {
            return TriState.UNKNOWN;
        }
        return TriState.of(tickInProgress() - useStartedIn >= TICKS_TO_CHARGE);
    }

    private void newPlayer() {
        setAutoSpinAttack(false);
        player.queueToPostPing(this::clearUse);
    }

    private void clearUse() {
        spinAttack.lastRelease(RiptideRelease.NONE);
        useStartedIn = NOT_STARTED;
    }

    private void setAutoSpinAttack(boolean autoSpinAttack) {
        if (autoSpinAttack != newestSpinning) {
            newestSpinning = autoSpinAttack;
            spinAttack.autoSpinAttack().set(autoSpinAttack);
        }
    }

    private long tickInProgress() {
        return ticks.count() + 1;
    }
}
