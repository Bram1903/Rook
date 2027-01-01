/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.position.EntityPosition;
import ac.rook.core.entity.position.ridden.MountInterpolation;
import ac.rook.core.entity.position.ridden.RiddenPosition;
import ac.rook.core.entity.position.ridden.UncontrolledMotion;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.push.fluid.VehicleCurrent;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import lombok.AccessLevel;
import lombok.Getter;

final class DrivenPosition {

    private final ClientTicks ticks;

    @Getter(AccessLevel.PACKAGE)
    private final Area motion = new Area().set(0.0, 0.0, 0.0);

    private final Area still = new Area().set(0.0, 0.0, 0.0);
    private final Area dismountMotion = new Area();
    private final Area moved = new Area();
    private final PossiblePosition within = new PossiblePosition();

    DrivenPosition(ClientTicks ticks) {
        this.ticks = ticks;
    }

    void simulated(SimulationResult result, TrackedEntity driven, Location sent, Area interpolation) {
        RiddenPosition position = driven.position().ridden();
        if (result.hasOffset()) {
            position.moveInvalid();
        } else if (result.branchCount() == 0) {
            drivenUnchecked(driven.position(), sent);
        } else if (result.tick().vehicle().mounting()
                && result.tick().vehicle().mount().atRest()) {
            findMotion(result, interpolation);
            position.placeAt(sent, ticks.count());
        } else {
            findMotion(result, interpolation);
            moved.set(motion);
            Tick tick = result.tick();
            if (position.driven().mount().mayInterpolate(ticks.count())
                    && tick.vehicle().interpolation().mayStepUp()) {
                moved.y().include(tick.attributes().stepHeight().max());
            }
            position.interpolateTo(sent, moved, ticks.count());
        }
        findFall(result, position.uncontrolledMotion());
    }

    private static void findFall(SimulationResult result, UncontrolledMotion uncontrolled) {
        Tick tick = result.tick();
        PossibleVelocities velocities = result.next();
        if (result.hasOffset() || result.branchCount() == 0) {
            uncontrolled.fallUnknown();
        } else if (tick.vehicle().mounting()) {
            Span motion = tick.vehicle().mount().vertical();
            Span gravity = tick.attributes().gravity();
            if (tick.vehicle().mount().certainlyFalls()) {
                uncontrolled.fell(
                        (motion.min() - gravity.max()) * AirTravel.VERTICAL_AIR_DRAG,
                        (motion.max() - gravity.min()) * AirTravel.VERTICAL_AIR_DRAG);
            } else {
                uncontrolled.fallUnknown();
            }
        } else if (velocities.isEmpty()) {
            uncontrolled.fallUnknown();
        } else {
            double lowest = Double.POSITIVE_INFINITY;
            double highest = Double.NEGATIVE_INFINITY;
            for (int index = 0; index < velocities.count(); index++) {
                Span motion = velocities.area(index).y();
                lowest = Math.min(lowest, motion.min());
                highest = Math.max(highest, motion.max());
            }
            uncontrolled.fell(lowest, highest);
        }
    }

    // LivingEntity.travel, in a tick it certainly took
    private static boolean slowed(Tick tick) {
        return tick.vehicle().ticked().isTrue() && tick.attributes().defaultDrag();
    }

    // ServerboundMoveVehiclePacket.fromEntity sends where an interpolation goes to, and the vehicle may be anywhere on
    // it
    private void drivenUnchecked(EntityPosition position, Location sent) {
        RiddenPosition ridden = position.ridden();
        MountInterpolation mount = ridden.driven().mount();
        boolean mayInterpolate = mount.mayInterpolate(ticks.count());
        ridden.placeAt(sent, ticks.count());
        if (mayInterpolate) {
            position.placeWithin(within.set(mount.within()).include(sent.x(), sent.y(), sent.z()));
        }
    }

    // a move that could not be leaves nothing to go on with
    void left(TrackedEntity left, SimulationResult result) {
        PossibleVelocities velocities = result.next();
        if (velocities.isEmpty() && result.branchCount() > 0 && !result.hasOffset()) {
            left.position()
                    .ridden()
                    .uncontrolledMotion()
                    .riderDismountedEarly(result.tick().vehicle().mount().gained(), slowed(result.tick()));
            return;
        }
        if (velocities.isEmpty() || result.hasOffset()) {
            left.position().ridden().uncontrolledMotion().stop();
            return;
        }
        Tick tick = result.tick();
        if (tick.vehicle().mounting()
                && !tick.vehicle().mount().mayBeLifted()) { // its moves may hold two ticks, its motion not
            dismountMotion.set(tick.vehicle().mount().gained());
            VehicleCurrent.widenDismounted(tick, dismountMotion);
            left.position().ridden().uncontrolledMotion().riderDismountedEarly(dismountMotion, slowed(tick));
            return;
        }
        dismountMotion.set(velocities.area(0));
        for (int index = 1; index < velocities.count(); index++) {
            dismountMotion.include(velocities.area(index));
        }
        VehicleCurrent.widenDismounted(tick, dismountMotion);
        left.position().ridden().uncontrolledMotion().riderDismounted(dismountMotion);
    }

    // MountVelocities.widen has the interpolation in the movement of a tick on a new mount
    private void findMotion(SimulationResult result, Area interpolation) {
        boolean mounting = result.tick().vehicle().mounting();
        motion.clear();
        for (int index = 0; index < result.branchCount(); index++) {
            Branch branch = result.branch(index);
            if (branch.fits()) {
                include(motion.x(), branch.movement().x(), interpolation.x(), mounting);
                include(motion.y(), branch.movement().y(), interpolation.y(), mounting);
                include(motion.z(), branch.movement().z(), interpolation.z(), mounting);
                motion.y().include(motion.y().max() + branch.lift().max());
            }
        }
        if (motion.x().isEmpty()) {
            motion.set(still);
        }
    }

    private static void include(Span motion, Span movement, Span interpolation, boolean mounting) {
        motion.include(movement.min() - (mounting ? interpolation.min() : 0.0));
        motion.include(movement.max() - (mounting ? interpolation.max() : 0.0));
    }
}
