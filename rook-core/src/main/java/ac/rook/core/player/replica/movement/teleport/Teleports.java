/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.teleport;

import ac.rook.core.simulation.tick.position.Location;
import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;

// every teleport the server sent and the client has not accepted, oldest first. ClientPacketListener.handleMovePlayer
// accepts each in the order it arrives, on every level and across a respawn
public final class Teleports {

    private final ArrayDeque<Teleport> pending = new ArrayDeque<>();

    @Getter
    private @Nullable Teleport acknowledging;

    @Getter
    private Vector3d acknowledgedFrom = Vector3d.of(0.0, 0.0, 0.0);

    @Getter
    private @Nullable Vector3d landed;

    @Getter
    private boolean landedThisTick;

    private long sentBeforeVehicle;

    @Getter
    private boolean known = true;

    @Getter
    private int leftOut;

    @Getter
    private long pingBefore;

    @Getter
    private long rideBefore; // the newest mount or dismount sent ahead of it, which the client has by then

    @Getter
    private long lateAccepts;

    private int late;

    @Getter
    private long sent;

    public boolean pending() {
        return !pending.isEmpty();
    }

    // whether the client still has to go to a place of the server, from wherever it is. A relative one keeps where it
    // is
    public boolean positionPending() {
        if (pending.isEmpty()) {
            return false;
        }
        for (Teleport teleport : pending) {
            if (!teleport.relativePosition()) {
                return true;
            }
        }
        return false;
    }

    // where the pending ones put a client that is there now
    public Vector3d applyPending(Vector3d place) {
        Vector3d applied = place;
        for (Teleport teleport : pending) {
            applied = teleport.applyTo(applied);
        }
        return applied;
    }

    public long accepted() {
        return sent - pending.size();
    }

    public boolean late() {
        return late > 0;
    }

    public @Nullable Teleport oldest() {
        return pending.peekFirst();
    }

    public void acknowledging(Teleport teleport, Vector3d from) {
        acknowledging = teleport;
        acknowledgedFrom = from;
    }

    // ServerPlayer.startRiding sends its own ahead of the passengers, and the client accepts it as a rider. A relative
    // one goes on from the newest accepted position, since the client may be where no move may have brought it
    public void land(Teleport teleport, @Nullable Location newestAccepted, Vector3d clientAt) {
        if (accepted() <= sentBeforeVehicle) {
            return;
        }
        Vector3d from = newestAccepted == null || landedThisTick
                ? landed
                : Vector3d.of(newestAccepted.x(), newestAccepted.y(), newestAccepted.z());
        landed = teleport.applyTo(from != null ? from : clientAt);
        landedThisTick = true;
    }

    public void changedVehicle() {
        sentBeforeVehicle = sent;
        landed = null;
        landedThisTick = false;
    }

    public void simulated() {
        landedThisTick = false;
    }

    public void acknowledging(@Nullable Teleport teleport) {
        acknowledging = teleport;
    }

    public void sent(Teleport teleport) {
        sent++;
        pending.addLast(teleport);
    }

    // ServerGamePacketListenerImpl.handleAcceptTeleportPacket waits for the newest one alone, so an accept ends those
    // before it too
    @Nullable
    public Teleport accept(int id) {
        leftOut = 0;
        known = pending.stream().anyMatch(teleport -> teleport.id() == id);
        if (!known) {
            return null;
        }
        Teleport accepted = pending.removeFirst();
        while (accepted.id() != id) {
            accepted = pending.removeFirst();
            leftOut++;
        }
        pingBefore = accepted.pingBefore();
        rideBefore = accepted.rideBefore();
        late = Math.max(0, late - leftOut - 1);
        return accepted;
    }

    public void acceptOverdue(Teleport teleport) {
        if (pending.contains(teleport)) {
            lateAccepts++;
            late++;
        }
    }
}
