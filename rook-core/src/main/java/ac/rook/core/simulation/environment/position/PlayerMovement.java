/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.position;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.mod.ForgeClient;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.player.SetCamera;
import ac.rook.protocol.world.entity.player.mode.GameMode;

public final class PlayerMovement {

    private static final long NEVER = Long.MIN_VALUE;

    private final RookPlayer player;
    private final SplitState<Boolean> newPlayer;
    private final SplitState<Boolean> otherCamera;
    private long teleportsBefore;
    private long knockbacksBefore;
    private TriState keepsMotion = TriState.FALSE;
    private boolean spawned;
    private boolean wasNewPlayer;
    private boolean wasOtherCamera;
    private boolean wasUnseen; // on foot, where a passenger is on its seat all the same
    private boolean received; // the ping ahead of the newest player, which the client returns before it is that player
    private long pickedAt = NEVER;
    private int silentTicks;

    public PlayerMovement(RookPlayer player) {
        this.player = player;
        this.newPlayer = player.transactions().splitState(false);
        this.otherCamera = player.transactions().splitState(false);
    }

    // ClientPacketListener.handleRespawn leaves a new player its motion along with its entity data
    public void newPlayer(AfterContext context, boolean keepsMotion) {
        if (!context.cancelled()) {
            newPlayer.replace(true); // the last move of the player before may come between the pings around it
            teleportsBefore = player.teleports().sent();
            knockbacksBefore = player.velocities().sent();
            this.keepsMotion = keepsMotion ? motionBefore() : TriState.FALSE;
            spawned = false;
            silentTicks = 0;
            otherCamera.set(false);
            player.transactions().queueToPrePing(() -> {
                received = true;
                pickedAt = NEVER;
            });
        }
    }

    // one still to spawn starts at rest, and may move ahead of the next
    private TriState motionBefore() {
        return spawned ? TriState.TRUE : keepsMotion.or(TriState.UNKNOWN);
    }

    // ClientPacketListener.handleSetCamera ignores an entity the client does not have
    public void setCamera(SetCamera packet, AfterContext context) {
        boolean own = packet.entityId() == player.user().entityId();
        if (!context.cancelled() && (own || player.entities().mayExist(packet.entityId()))) {
            otherCamera.set(!own);
        }
    }

    // LocalPlayer.tick runs only once the level has loaded, and in vanilla its first run sends the position. A position
    // ahead of the accept is that of the player before
    public void applyTo(Tick tick) {
        // a teleport sent behind the respawn is accepted behind it
        boolean placed = player.teleports().accepted() > teleportsBefore;
        if (placed) {
            newPlayer.confirmByClient();
        }
        SentPosition current = player.positions().current();
        boolean moved = current.positionSent()
                || ForgeClient.keepsLastSent(player.user())
                        && player.clientLoad().loaded().isTrue();
        TriState unmoved = newPlayer.is(true);
        boolean first = unmoved.isTrue() && placed && moved;
        boolean spawns = !spawned && unmoved.isTrue() && newPlayer.newestConfirmed();
        tick.spawn().newPlayer(unmoved.isTrue() ? !first : unmoved.isUnknown() && !moved);
        tick.spawn().firstTick(spawns).keepsMotion(keepsMotion).knockbacksBefore(knockbacksBefore);
        tick.spawn().firstMove(spawns || wasNewPlayer);
        wasNewPlayer = tick.spawn().newPlayer();
        spawned |= spawns;
        if (first) {
            tick.previous().onGround(false);
        }
        tick.spawn().accepted(tick.spawn().newPlayer() && placed);
        if (tick.spawn().accepted()) {
            // LocalPlayer.sendPosition, a new player sends its position ahead of any status
            player.positions().writing().stayAtAccepted();
            tick.current().position(current.acceptedX(), current.acceptedY(), current.acceptedZ());
        }
        if (unmoved.isTrue() && (moved || placed && reminderMissed())) {
            newPlayer.setByClient(false);
        }
        applyCamera(tick);
    }

    private void applyCamera(Tick tick) {
        // LocalPlayer.sendPosition sends nothing with the camera on another entity, and a passenger only its rotation
        boolean own = player.positions().current().positionSent()
                || player.positions().movesThisTick() > 0
                        && player.vehicle().riding().isFalse();
        if (own && otherCamera.confirmed() && !otherCamera.newest()) {
            otherCamera.setByClient(false);
        }
        TriState other = otherCamera.is(true);
        if (own && other.isUnknown()) {
            other = TriState.FALSE;
        }
        tick.otherCamera(other);
        tick.cameraReturned(wasUnseen && other.canBeFalse());
        wasOtherCamera = other.canBeTrue();
        wasUnseen = wasOtherCamera && player.vehicle().riding().canBeFalse();
    }

    // LocalPlayer.sendPosition, a loaded client that moves itself sends its position by the reminder at the latest
    private boolean reminderMissed() {
        boolean sends = player.clientLoad().ticksPlayer()
                && otherCamera.is(true).isFalse()
                && player.vehicle().riding().isFalse();
        silentTicks = sends ? silentTicks + 1 : 0;
        return silentTicks >= Positions.REMINDER_TICKS;
    }

    // whether a click may be of a new player ahead of its first tick, which Minecraft.tick runs behind the click
    public boolean mayPickUnticked(long tick) {
        if (!received || !wasNewPlayer && newPlayer.is(true).isFalse()) {
            return false;
        }
        if (pickedAt == NEVER) {
            pickedAt = tick;
        }
        return pickedAt == tick;
    }

    public boolean movedUnseen() {
        return wasOtherCamera;
    }

    public boolean mayBeOtherCamera() {
        return wasOtherCamera || otherCamera.is(true).canBeTrue();
    }

    public boolean certain() {
        return newPlayer.is(true).isFalse()
                && otherCamera.is(true).isFalse()
                && player.vehicle().riding().isFalse()
                && player.gameMode().is(GameMode.SPECTATOR).isFalse();
    }
}
