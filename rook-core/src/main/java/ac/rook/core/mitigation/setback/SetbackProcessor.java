/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.setback;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.recorded.EndedSetback;
import ac.rook.core.mitigation.recorded.StartedSetback;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.teleport.Teleport;
import ac.rook.core.player.replica.movement.teleport.Teleports;
import ac.rook.core.player.replica.vehicle.VehicleSetback;
import ac.rook.core.simulation.setback.Setback;
import ac.rook.core.simulation.setback.SetbackPath;
import ac.rook.core.simulation.setback.SetbackPosition;
import ac.rook.protocol.geometry.vector.Vector3d;

public final class SetbackProcessor {

    private static final long NEVER = Long.MIN_VALUE;
    private static final int NO_VEHICLE = Integer.MIN_VALUE;

    private final RookPlayer player;
    private final MitigationActions actions;

    private long startedAt = NEVER;
    private long vehicleStartedAt = NEVER;

    public SetbackProcessor(RookPlayer player, MitigationActions actions) {
        this.player = player;
        this.actions = actions;
    }

    // as the server has it, which is what a setback moves
    public boolean inVehicle() {
        return player.vehicle().newest() != null;
    }

    public boolean running(long nanos) {
        return player.simulation().setback().current().running(nanos)
                || player.vehicle().setback().running(nanos);
    }

    // a client that rides on after the server put it down has no place of its own to go back to
    public boolean canStart(SetbackPath path) {
        return inVehicle() || !path.isEmpty() && !player.simulation().setback().driving();
    }

    public boolean tryStart(long nanos) {
        if (inVehicle()) {
            startVehicle(SetbackPath.NONE, nanos);
            return true;
        }
        SetbackPath path = path(nanos);
        if (path.isEmpty()) {
            return player.simulation().setback().current().running();
        }
        start(path, nanos);
        return true;
    }

    // a client that holds its pongs may still ride, on foot at the server where the teleport of its dismount put it,
    // and has no accepted position in its first tick on foot
    public SetbackPath path(long nanos) {
        Setback setback = player.simulation().setback();
        Teleports teleports = player.teleports();
        if (teleports.positionPending()) {
            return SetbackPath.NONE;
        }
        Vector3d landed = teleports.landed();
        boolean mayRide = player.vehicle().riding().canBeTrue();
        if (landed == null || setback.hasPosition() && !mayRide && !teleports.landedThisTick()) {
            return setback.path(nanos);
        }
        return setback.current().mayStart(nanos) ? setback.repeatPath(landed) : SetbackPath.NONE;
    }

    public void start(SetbackPath path, long nanos) {
        if (inVehicle()) {
            startVehicle(player.simulation().setback().driving() ? path : SetbackPath.NONE, nanos);
            return;
        }
        Teleports teleports = player.teleports();
        SetbackPath behind = teleports.pending() ? path.moved(teleports::applyPending) : path;
        player.simulation().setback().start(behind, teleports.sent(), nanos);
        actions.setback(player, behind.positions());
        startedAt = nanos;
        player.recording().event(StartedSetback.TYPE, new StartedSetback(false, behind), nanos);
    }

    // the server moves no vehicle of somebody who got off it, so the setback of that ride is sent in the next one,
    // unless the client has it where the server does by then
    public void mounted(boolean wasCertainlyOff, long nanos) {
        TrackedEntity ridden = player.vehicle().newest();
        if (ridden != null) {
            player.vehicle().setback().mounted(ridden.id());
        }
        boolean wasCancelled = ridden != null && ridden.riding().moveCancelled();
        if (wasCancelled && !(wasCertainlyOff && ridden.position().atServerPosition())) {
            sendVehicle(SetbackPath.NONE, nanos);
        }
    }

    // one the client ignored is sent again with the next move, as its rider steers by then
    public boolean cancelsVehicleMove(long nanos) {
        VehicleSetback setback = player.vehicle().setback();
        if (setback.ignored() && player.vehicle().moves().current().putByServer()) {
            setback.clearIgnored();
        } else if (setback.ignored()) {
            sendVehicle(SetbackPath.NONE, nanos);
        }
        return setback.running(nanos);
    }

    private void startVehicle(SetbackPath path, long nanos) {
        if (!player.vehicle().setback().running(nanos)) {
            sendVehicle(path, nanos);
        }
    }

    private void sendVehicle(SetbackPath path, long nanos) {
        TrackedEntity ridden = player.vehicle().newest();
        player.vehicle().setback().start(ridden == null ? NO_VEHICLE : ridden.id(), nanos);
        vehicleStartedAt = nanos;
        SetbackPosition position = path.isEmpty() ? null : path.positions().getLast();
        actions.setBackVehicle(player, player.simulation().setback().driven(), position);
        player.recording().event(StartedSetback.TYPE, new StartedSetback(true, path), nanos);
    }

    // a newer teleport is where the player goes from here, and going back to this one would undo it
    public void repeatTeleport(long nanos) {
        Teleports teleports = player.teleports();
        Teleport accepted = teleports.acknowledging();
        boolean moreToCome = player.simulation().setback().current().hasTeleportsLeft(teleports.sent(), nanos);
        if (accepted != null && !teleports.positionPending() && !moreToCome) {
            Vector3d landed = teleports.landed();
            Vector3d position = landed != null ? landed : accepted.applyTo(teleports.acknowledgedFrom());
            start(player.simulation().setback().repeatPath(position), nanos);
        }
    }

    public void tickEnd(long nanos) {
        if (startedAt != NEVER && !player.simulation().setback().current().running()) {
            player.recording().event(EndedSetback.TYPE, new EndedSetback(false, startedAt), nanos);
            startedAt = NEVER;
            repeatKnockback(nanos);
        }
        if (vehicleStartedAt != NEVER && !player.vehicle().setback().running()) {
            player.recording().event(EndedSetback.TYPE, new EndedSetback(true, vehicleStartedAt), nanos);
            vehicleStartedAt = NEVER;
        }
    }

    private void repeatKnockback(long nanos) {
        SetbackPath path = player.simulation().setback().overwrittenPath(nanos);
        if (!path.isEmpty() && !inVehicle()) {
            start(path, nanos);
        }
    }
}
