/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.position.ridden.UncontrolledMotion;
import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.environment.knockback.VehicleKnockbacks;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;

// the interpolation of a driven vehicle to where the server teleported it
final class VehicleTeleports {

    private final VehicleKnockbacks knockbacks;
    private final Mounting mounting;
    private final Area target = new Area().clear();
    private boolean wasActive;

    VehicleTeleports(VehicleKnockbacks knockbacks, Mounting mounting) {
        this.knockbacks = knockbacks;
        this.mounting = mounting;
    }

    void clear() {
        target.clear();
        wasActive = false;
    }

    // it follows the vehicle's own motion a tick late, as the one to a mount
    boolean applyTo(Tick tick, TrackedEntity vehicle) {
        Location from = tick.previous();
        Area interpolated = tick.vehicle().interpolation().movement();
        Area motion = tick.vehicle().teleportMotion().set(0.0, 0.0, 0.0);
        UncontrolledMotion uncontrolled = vehicle.position().ridden().uncontrolledMotion();
        mounting.applyInterpolation(interpolated, from, uncontrolled);
        tick.vehicle().mount().currentTicks(uncontrolled.currentTicks());
        boolean active = knockbacks.collectTeleports(vehicle.id(), from, target, motion) || mounting.teleportActive();
        boolean teleporting = active || wasActive;
        Span vertical = tick.vehicle().mount().vertical().set(uncontrolled.vertical());
        double highestMove = mounting.highestMove(vertical.max());
        tick.vehicle()
                .mount()
                .highestMove(teleporting ? Double.POSITIVE_INFINITY : highestMove)
                .atRest(mounting.atRest() && !teleporting);
        if (!target.x().isEmpty()) {
            includeInterpolation(interpolated.x(), target.x(), from.x());
            includeInterpolation(interpolated.y(), target.y(), from.y());
            includeInterpolation(interpolated.z(), target.z(), from.z());
        }
        if (!active) {
            target.clear();
        }
        wasActive = active;
        return teleporting;
    }

    private static void includeInterpolation(Span interpolated, Span target, double from) {
        Mounting.addWithin(interpolated, target.min() - from, target.max() - from);
    }
}
