/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback;

import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.List;

public final class RunningSetback {

    private static final long MAX_SEND_NANOS = 21 * TickRate.DEFAULT_INTERVAL;

    private List<SetbackPosition> positions = List.of();
    private long teleportsSent;
    private boolean positionPending;
    private boolean running;
    private long lastTeleport;
    private long sentBy;

    @Getter(AccessLevel.PACKAGE)
    private boolean accepted;

    @Getter(AccessLevel.PACKAGE)
    private double fallen;

    private double height;

    @Getter(AccessLevel.PACKAGE)
    private Vector3d motion = Vector3d.ZERO;

    void update(Tick tick) {
        teleportsSent = tick.teleports().sent();
        positionPending = tick.teleports().positionPending();
        accepted = running && teleportsSent >= lastTeleport && !positionPending;
        running &= !accepted;
    }

    // at once, a client that holds its packets back ends no tick in which to count it
    public void teleportSent(long teleports, long nanos) {
        teleportsSent = teleports;
        sentBy = nanos + MAX_SEND_NANOS;
    }

    void start(List<SetbackPosition> positions, long sent, long nanos) {
        running = true;
        this.positions = positions;
        fallen = positions.getLast().fallenAfter();
        height = positions.getLast().position().y();
        motion = positions.getLast().motion();
        lastTeleport = sent + positions.size();
        sentBy = nanos + MAX_SEND_NANOS;
    }

    // after the teleports the server did send. False for a setback that is over
    boolean end(List<SetbackPosition> path, int sent, Vector3d leftWith) {
        if (!running || path != positions) {
            return false;
        }
        lastTeleport += sent - path.size();
        motion = leftWith;
        fallen = 0.0;
        if (sent > 0) {
            SetbackPosition last = path.get(Math.min(sent, path.size()) - 1);
            fallen = last.fallenAfter();
            height = last.position().y();
        }
        return true;
    }

    // a place above the last one was left before the fall to that one
    double fallenAt(double y) {
        return Math.max(0.0, fallen - Math.max(0.0, y - height));
    }

    public boolean mayStart(long nanos) {
        return !running(nanos) && !positionPending;
    }

    public boolean running() {
        return running;
    }

    public boolean running(long nanos) {
        boolean neverSent = teleportsSent < lastTeleport && nanos > sentBy;
        running &= !neverSent;
        return running;
    }

    // whether the server has yet to send some of its teleports
    public boolean hasTeleportsLeft(long sent, long nanos) {
        return running(nanos) && sent < lastTeleport;
    }
}
