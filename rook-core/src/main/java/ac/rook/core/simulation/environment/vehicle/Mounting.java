/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle;

import ac.rook.core.entity.position.ridden.DrivenInterpolation;
import ac.rook.core.entity.position.ridden.MountInterpolation;
import ac.rook.core.entity.position.ridden.RiddenPosition;
import ac.rook.core.entity.position.ridden.UncontrolledMotion;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.push.fluid.VehicleCurrent;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.tick.vehicle.RemountInterpolation;
import ac.rook.core.simulation.tick.vehicle.TickVehicle;
import ac.rook.core.world.collision.BlockCollision;
import lombok.AccessLevel;
import lombok.Getter;

final class Mounting {

    @Getter(AccessLevel.PACKAGE)
    private final Area interpolation = new Area();

    private PossiblePosition bounds = new PossiblePosition();
    private boolean first;
    private boolean active;
    private boolean stands;
    private boolean sendsLastMotion;
    private double highestBefore;

    @Getter(AccessLevel.PACKAGE)
    private boolean teleportActive;

    private boolean wasActive;
    private boolean wasUncontrolled;

    @Getter(AccessLevel.PACKAGE)
    private boolean startSent;

    private boolean mounting;
    private boolean mounted;
    private int ticksDriven;
    private int unsentTicks;

    @Getter(AccessLevel.PACKAGE)
    private RemountInterpolation remountInterpolation = RemountInterpolation.NONE;

    void update(RiddenPosition position, boolean first, boolean loaded, long tick) {
        DrivenInterpolation driven = position.driven();
        MountInterpolation mount = driven.mount();
        bounds = mount.within();
        this.first = first;
        startSent = !first && (mounted || !wasActive);
        if (first) {
            mount.driven(tick);
        }
        stands = driven.certainlyStands(tick);
        sendsLastMotion = position.sendsLastMotion(tick);
        active = mount.mayInterpolate(tick);
        teleportActive = driven.teleportActive(tick);
        if (first) {
            ticksDriven = 0;
            unsentTicks = loaded ? position.ticksSinceMount(tick) : 0;
            mounted = false;
        }
        remountInterpolation = mounted ? remountInterpolation(mount) : RemountInterpolation.NONE;
        ticksDriven++;
        mounting = !mounted;
        mounted |= startSent && !active;
        wasUncontrolled = false;
    }

    private RemountInterpolation remountInterpolation(MountInterpolation mount) {
        if (active) {
            return wasActive && !mount.isPending() ? RemountInterpolation.GOES_ON : RemountInterpolation.STARTS;
        }
        if (wasUncontrolled) {
            return RemountInterpolation.ENDED_UNCONTROLLED;
        }
        return wasActive ? RemountInterpolation.ENDS : RemountInterpolation.NONE;
    }

    // ServerboundMoveVehiclePacket.fromEntity sends the target of an interpolation, which follows the rider a tick
    // late, so the one after it moves by two ticks
    int mountingTicks() {
        if (!mounting) {
            return 0;
        }
        return wasActive ? 2 * ticksDriven - 1 : ticksDriven;
    }

    int unsentTicks() {
        return mounting ? unsentTicks : 0;
    }

    int sentTicks() {
        return wasActive ? 2 : 1;
    }

    // where the client sends the mount itself and not the end of its interpolation
    boolean atRest() {
        return stands;
    }

    double highestMove(double highest) {
        double before = highestBefore;
        highestBefore = highest;
        if (first) {
            return stands ? interpolation.y().max() + highest : Double.POSITIVE_INFINITY;
        }
        boolean shown = stands || sendsLastMotion;
        return shown ? Math.max(before, highest) : Double.POSITIVE_INFINITY;
    }

    // where the server had it, to which it may interpolate
    void put() {
        stands = false;
        sendsLastMotion = false;
    }

    void applyStart(Location into) {
        into.position(bounds.centerX(), bounds.centerY(), bounds.centerZ());
    }

    void applyInterpolation(Area into, Location last, UncontrolledMotion uncontrolled) {
        into.set(0.0, 0.0, 0.0);
        interpolation.set(0.0, 0.0, 0.0);
        if (remountInterpolation == RemountInterpolation.ENDED_UNCONTROLLED) {
            interpolation.x().set(bounds.minX() - last.x(), bounds.maxX() - last.x());
            interpolation.y().set(bounds.minY() - last.y(), bounds.maxY() - last.y());
            interpolation.z().set(bounds.minZ() - last.z(), bounds.maxZ() - last.z());
            into.set(interpolation);
            return;
        }
        if (!mounting && remountInterpolation != RemountInterpolation.STARTS) {
            return;
        }
        if (first || active || wasActive) {
            addWithin(interpolation.x(), bounds.minX() - last.x(), bounds.maxX() - last.x());
            addWithin(interpolation.y(), bounds.minY() - last.y(), bounds.maxY() - last.y());
            addWithin(interpolation.z(), bounds.minZ() - last.z(), bounds.maxZ() - last.z());
        }
        into.add(interpolation);
        if (mounting) {
            uncontrolled.addTo(into, sentTicks());
        }
    }

    // a column, a bounce, a current and a geyser move the vehicle in the tick after, which may start past them
    void applySurroundings(Tick tick) {
        TickVehicle vehicle = tick.vehicle();
        BlockCollision collision = tick.collision();
        if (first) {
            vehicle.mount().bubbleColumns().clear();
            vehicle.mount().bounce(0.0);
            vehicle.mount().current(0.0);
            vehicle.mount().geysers(0);
        }
        if (mounting) {
            vehicle.mount().bubbleColumns().include(collision.bubbleColumns());
            vehicle.mount()
                    .bounce(Math.max(
                            vehicle.mount().bounce(),
                            collision.ground().bounce().max()));
            vehicle.mount()
                    .current(Math.max(vehicle.mount().current(), VehicleCurrent.maxPush(collision.fluids(), true)));
            vehicle.mount().geysers(Math.max(vehicle.mount().geysers(), collision.geysers()));
        }
    }

    static void addWithin(Span into, double min, double max) {
        into.add(Math.min(min, 0.0), Math.max(max, 0.0));
    }

    void uncontrolled() {
        mounted = true;
        wasActive = false;
        wasUncontrolled = true;
    }

    void tickEnd() {
        wasActive = active;
    }
}
