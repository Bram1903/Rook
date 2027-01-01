/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.flags;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.glide.GlideConditions;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.event.Animate;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.entity.Entity;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.data.field.entity.SharedFlag;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;

import java.util.Set;

public final class FlagsTracker {

    private final RookPlayer player;
    private final Flags flags;
    private final Vehicle vehicle;
    private final GlideConditions glideConditions;
    private final SplitState<Boolean> sprintingSent; // LocalPlayer.wasSprinting
    private final boolean keepsSprintAsPassenger; // before LocalPlayer.shouldStopRunSprinting
    private boolean passenger;

    public FlagsTracker(RookPlayer player) {
        this.player = player;
        this.flags = player.flags();
        this.vehicle = player.vehicle();
        this.glideConditions = new GlideConditions(player);
        this.sprintingSent = player.transactions().splitState(false);
        this.keepsSprintAsPassenger = player.user().protocol().isBefore(Release.V1_21_5);
    }

    public void setEntityData(SetEntityData packet, AfterContext context) {
        if (!player.isOwn(packet.entityId(), context)) {
            return;
        }
        EntityData data = packet.entityData(EntityType.PLAYER);
        Set<SharedFlag> shared = data.get(Entity.SHARED_FLAGS);
        if (shared != null) {
            flags.sprinting().set(shared.contains(SharedFlag.SPRINTING));
            flags.swimming().set(shared.contains(SharedFlag.SWIMMING));
            flags.fallFlying().set(shared.contains(SharedFlag.FALL_FLYING));
            player.deniedGlideLimit().written(shared.contains(SharedFlag.FALL_FLYING));
            flags.lastWrite(player.transactions().lastTransactionSent());
        }
        Pose pose = data.get(Entity.POSE);
        if (pose != null) {
            flags.pose().set(pose);
        }
        if (data.has(LivingEntity.SLEEPING_POSITION)) {
            BlockPosition bed = data.get(LivingEntity.SLEEPING_POSITION);
            flags.sleeping().set(bed != null);
            if (bed != null) {
                flags.bed(bed);
            }
        }
        Boolean noGravity = data.get(Entity.NO_GRAVITY);
        if (noGravity != null) {
            flags.noGravity().set(noGravity);
        }
    }

    // ClientPacketListener.handleAnimate wakes the player ahead of the data that says so
    public void animate(Animate packet, AfterContext context) {
        if (Animate.Action.WAKE_UP.equals(packet.action()) && player.isOwn(packet.entityId(), context)) {
            flags.sleeping().set(false);
        }
    }

    public void playerCommand(PlayerCommand packet) {
        PlayerCommand.Action action = packet.action();
        if (PlayerCommand.Action.START_SPRINTING.equals(action)) {
            sprint(true);
        } else if (PlayerCommand.Action.STOP_SPRINTING.equals(action)) {
            sprint(false);
        } else if (PlayerCommand.Action.START_FALL_FLYING.equals(action)) {
            startGlide();
        }
    }

    private void sprint(boolean sprinting) {
        flags.sprintingRepeated(sprintingSent.is(sprinting));
        flags.sprintStarted(sprinting
                && sprintingSent.is(true).isFalse()
                && flags.sprinting().is(true).isFalse());
        flags.sprintChangesThisTick(flags.sprintChangesThisTick() + 1);
        sprintingSent.setByClient(sprinting);
        flags.sprinting().setByClient(sprinting);
    }

    private void startGlide() {
        flags.glideStartsThisTick(flags.glideStartsThisTick() + 1);
        flags.glideRepeated(flags.fallFlying().is(true));
        if (glideConditions.mayStart()) {
            flags.fallFlying().setByClient(true);
            player.deniedGlideLimit().started();
        }
    }

    // LocalPlayer.sendPosition sends its sprint flag where it differs from the last it sent, so behind a tick's packets
    // the flag is what it sent, whatever the server wrote in between
    public void updateSprinting(boolean attacked) {
        boolean mayHaveKeptSprint = passenger && keepsSprintAsPassenger;
        passenger = vehicle.riding().isTrue() && !vehicle.moves().current().sent();
        TriState previous = flags.sprinting().is(true);
        boolean mayDiffer = !previous.equals(sprintingSent.is(true));
        if (!sprintingSent.certain()
                || mayDiffer && !player.clientLoad().loaded().isTrue()) {
            flags.sprintStartedAgain(TriState.UNKNOWN);
            flags.sprintStoppedAgain(TriState.UNKNOWN);
            // as the server wrote it where the client has not ticked its player, and else as the client sent it
            mayBecome(flags.sprinting(), sprintingSent);
            return;
        }
        boolean sprinting = sprintingSent.confirmed() && !passenger;
        flags.sprinting().setByClient(sprinting);
        TriState restarted = restarted(sprinting, previous, attacked);
        flags.sprintStartedAgain(mayHaveKeptSprint ? restarted.and(TriState.UNKNOWN) : restarted);
        boolean mayStopKeptSprint = mayHaveKeptSprint && flags.sprintChangesThisTick() > 0;
        TriState stopped = mayStopKeptSprint ? previous.or(TriState.UNKNOWN) : previous;
        flags.sprintStoppedAgain(sprinting ? TriState.FALSE : stopped);
    }

    private static void mayBecome(SplitState<Boolean> state, SplitState<Boolean> other) {
        if (state.certain() && other.is(!state.confirmed()).canBeTrue()) {
            state.mayBeSetByClient(!state.confirmed());
        }
    }

    public void tickEnd() {
        flags.sprintChangesThisTick(0);
        flags.sprintStarted(false);
        flags.glideStartsThisTick(0);
    }

    public void login(AfterContext context) {
        if (!context.cancelled()) {
            sprintingSent.replace(false);
            reset();
        }
    }

    // LocalPlayer.tick runs only once the client has loaded, so what it sent up to then was of the player before
    private void reset() {
        flags.sprinting().replace(false);
        flags.swimming().set(false);
        flags.fallFlying().replace(false);
        flags.pose().set(Pose.STANDING);
        flags.sleeping().set(false);
        flags.noGravity().set(false);
    }

    public void playerLoaded() {
        sprintingSent.confirmReplaced();
        flags.sprinting().confirmReplaced();
        flags.fallFlying().confirmReplaced();
    }

    public void respawn(Respawn packet, boolean keepsLastSent, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        boolean keepsData = packet.dataToKeep().contains(Respawn.DataToKeep.KEEP_ENTITY_DATA);
        if (!keepsData) {
            reset();
        }
        if (!keepsLastSent) {
            replaceSprintingSent(keepsData);
        }
    }

    private void replaceSprintingSent(boolean keepsData) {
        if (keepsData) {
            player.transactions().queueToPrePing(() -> mayBecome(sprintingSent, flags.sprinting()));
            player.transactions().queueToPostPing(this::keepSprint);
        } else {
            sprintingSent.replace(false);
        }
    }

    // ClientPacketListener.handleRespawn, a new player takes the sprint of the one before it as sent, also where
    // it ended on a vehicle, which sends none
    private void keepSprint() {
        TriState sprinting = flags.sprinting().is(true);
        if (sprinting.isUnknown()) {
            mayBecome(sprintingSent, flags.sprinting());
        } else {
            sprintingSent.setByClient(sprinting.isTrue());
        }
    }

    private static TriState restarted(boolean sprinting, TriState previous, boolean attacked) {
        if (!sprinting) {
            return TriState.FALSE;
        }
        if (previous.isFalse()) {
            return TriState.TRUE;
        }
        return previous.isUnknown() || attacked ? TriState.UNKNOWN : TriState.FALSE;
    }
}
