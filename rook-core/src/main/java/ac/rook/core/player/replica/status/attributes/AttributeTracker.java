/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.attributes;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.status.flags.Flags;
import ac.rook.core.simulation.result.SprintConditions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes.AttributeSnapshot;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;

import java.util.ArrayList;
import java.util.List;

public final class AttributeTracker {

    private static final Identifier SPRINTING_MODIFIER =
            Identifier.withDefaultNamespace("sprinting"); // LivingEntity.SPRINTING_MODIFIER_ID

    private final RookPlayer player;
    private final GameData data;
    private final Attributes attributes;
    private final double[] newest = new double[TrackedAttributes.TRACKED.size()];
    private final double[] bases = new double[TrackedAttributes.TRACKED.size()];
    private final boolean restartsWhenSlow;
    private long lastEnd; // the last ping sent as the server wrote the speed without the modifier of a sprint

    public AttributeTracker(RookPlayer player) {
        this.player = player;
        this.data = player.user().data();
        this.attributes = player.attributes();
        this.restartsWhenSlow = player.user().protocol().isBefore(Release.V1_21_5);

        for (int index = 0; index < newest.length; index++) {
            bases[index] = TrackedAttributes.defaultBase(data, index);
            newest[index] = TrackedAttributes.value(data, index, bases[index]);
        }
    }

    public void tickEnd() {
        attributes.appliedScale().tickEnd();
        boolean onBlock = player.positions().current().onGround()
                && player.simulation().onGround().valid().isTrue();
        attributes.frost().tickEnd(onBlock);
        if (restartsWhenSlow && SprintConditions.mayRestart(player)) {
            updateModifier(TriState.UNKNOWN, true);
        }
    }

    // ClientPacketListener.handleUpdateAttributes sets the base and replaces every modifier of each attribute sent
    public void updateAttributes(UpdateAttributes packet, AfterContext context) {
        if (!player.isOwn(packet.entityId(), context)) {
            return;
        }
        for (AttributeSnapshot snapshot : packet.attributes(TrackedAttributes.all())) {
            if (Attribute.MOVEMENT_SPEED.equals(snapshot.attribute())) {
                boolean sprinting = sprintingIndex(snapshot) >= 0;
                attributes.sprintModifier().set(TriState.of(sprinting));
                lastEnd = sprinting ? -1 : player.transactions().lastTransactionSent();
                attributes.frost().updateSpeed(withoutSprinting(snapshot));
            }
            int index = TrackedAttributes.index(snapshot.attribute());
            Double value = index < 0 ? null : data.attributeRanges().value(withoutSprinting(snapshot));
            if (value != null) {
                bases[index] = snapshot.base();
                set(index, value);
            }
        }
    }

    public void setEntityData(SetEntityData packet, AfterContext context) {
        if (player.isOwn(packet.entityId(), context)) {
            attributes.frost().update(packet.entityData(EntityType.PLAYER));
        }
    }

    private void set(int index, double value) {
        if (Double.compare(value, newest[index]) != 0) {
            newest[index] = value;
            attributes.value(index).set(value);
        }
    }

    // LivingEntity.setSprinting sets the modifier. Where the server wrote the flag alone, a start and a stop may come
    // without it: LocalPlayer.aiStep can start and stop within one tick, also later in the sprint
    public void playerCommand(PlayerCommand packet, TriState sprinted) {
        if (PlayerCommand.Action.START_SPRINTING.equals(packet.action())) {
            updateModifier(sprinted.not().or(TriState.UNKNOWN), true);
        } else if (PlayerCommand.Action.STOP_SPRINTING.equals(packet.action())) {
            updateModifier(sprinted.or(TriState.UNKNOWN), false);
        }
    }

    private void updateModifier(TriState again, boolean sprinting) {
        SplitState<TriState> modifier = attributes.sprintModifier();
        TriState value = TriState.of(sprinting);
        if (again.isTrue()) {
            modifier.setByClient(value);
        } else if (again.isUnknown() && !sprinting && endedByServer()) {
            modifier.mayBeSetByClient(value);
        } else if (again.isUnknown() && !modifier.is(value).isTrue()) {
            modifier.setByClient(TriState.UNKNOWN);
        }
    }

    // LivingEntity.setSprinting on the server: the speed comes behind the flag, so a flag it ended leaves no modifier
    private boolean endedByServer() {
        return lastEnd >= player.flags().lastWrite();
    }

    // LivingEntity.setSprinting puts the modifier back or takes it off, and LocalPlayer.aiStep calls it with no packet
    // where the server or the player's own attack changed the sprint since the last tick
    public void updateSprinting(Flags flags) {
        updateModifier(flags.sprintStartedAgain(), true);
        updateModifier(flags.sprintStoppedAgain(), false);
    }

    // handleLogin makes a new LocalPlayer, which has the default of each
    public void login(AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        attributes.sprintModifier().replace(TriState.FALSE);
        attributes.frost().thaw();
        attributes.frost().updateSpeed(TrackedAttributes.defaultSpeed(data));
        for (int index = 0; index < newest.length; index++) {
            bases[index] = TrackedAttributes.defaultBase(data, index);
            set(index, TrackedAttributes.value(data, index, bases[index]));
        }
    }

    // handleRespawn makes a new LocalPlayer, which takes every value of the old one where the packet says
    // KEEP_ATTRIBUTE_MODIFIERS, and only the base of each where it does not (AttributeMap.assignBaseValues)
    public void respawn(Respawn packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        if (!packet.dataToKeep().contains(Respawn.DataToKeep.KEEP_ENTITY_DATA)) {
            attributes.frost().thaw();
        }
        if (packet.dataToKeep().contains(Respawn.DataToKeep.KEEP_ATTRIBUTE_MODIFIERS)) {
            return;
        }
        attributes.sprintModifier().replace(TriState.FALSE);
        attributes
                .frost()
                .updateSpeed(AttributeSnapshot.of(
                        Attribute.MOVEMENT_SPEED, bases[TrackedAttributes.index(Attribute.MOVEMENT_SPEED)]));
        for (int index = 0; index < newest.length; index++) {
            set(index, TrackedAttributes.value(data, index, bases[index]));
        }
    }

    public void playerLoaded() {
        attributes.sprintModifier().confirmReplaced();
    }

    private static int sprintingIndex(AttributeSnapshot snapshot) {
        List<AttributeModifier> modifiers = snapshot.modifiers();
        for (int index = 0; index < modifiers.size(); index++) {
            if (SPRINTING_MODIFIER.equals(modifiers.get(index).id())) {
                return index;
            }
        }
        return -1;
    }

    private static AttributeSnapshot withoutSprinting(AttributeSnapshot snapshot) {
        int index = sprintingIndex(snapshot);
        if (index < 0) {
            return snapshot;
        }
        List<AttributeModifier> others = new ArrayList<>(snapshot.modifiers());
        others.remove(index);
        return snapshot.withModifiers(others);
    }
}
