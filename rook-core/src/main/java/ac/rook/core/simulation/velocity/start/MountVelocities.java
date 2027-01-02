/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.start;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.push.ApplyPushes;
import ac.rook.core.simulation.push.fluid.BubbleColumn;
import ac.rook.core.simulation.push.fluid.Geyser;
import ac.rook.core.simulation.push.fluid.VehicleCurrent;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.vehicle.TickVehicle;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.core.simulation.vehicle.MaxSpeed;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;
import ac.rook.core.simulation.velocity.max.MaxVehicleVelocity;

public final class MountVelocities {

    private static final double FULL_SPEED_TICKS = 1.0 / (1.0 - AirTravel.AIR_DRAG);

    private final MaxSpeed maxSpeed;
    private final BubbleColumn bubbleColumn = new BubbleColumn();
    private final Geyser geyser = new Geyser();
    private final PossibleVelocities atRest = new PossibleVelocities();
    private final Area still = new Area().set(0.0, 0.0, 0.0);
    private final Area interpolated = new Area();
    private final Area perTick = new Area();
    private final Area stayed = new Area();

    public MountVelocities(MaxSpeed maxSpeed) {
        this.maxSpeed = maxSpeed;
    }

    public PossibleVelocities atRest() {
        atRest.clear();
        atRest.add(still, Knockbacks.NONE, false);
        return atRest;
    }

    public void widen(Tick tick, Branch branch) {
        int ticks = tick.vehicle().mount().ticks();
        int unsentTicks = tick.vehicle().mount().unsentTicks();
        int ticksMoved = ticks + unsentTicks;
        int ticksSteered = steersItself(tick.mover()) ? ticksMoved : ticks;
        maxSpeed.maxTick(tick, perTick);
        interpolated.set(tick.vehicle().interpolation().movement());
        int sentTicks = tick.vehicle().interpolation().sentTicks();
        VehicleCurrent.widenMounted(tick, interpolated);
        widenBy(Math.min(ticksSteered, maxSpeed.maxTicks(tick) * sentTicks), ticksMoved);
        if (ticks == 1 && unsentTicks > 0) {
            widenByUnsent(tick, unsentTicks);
        }
        findGained(tick, ticksMoved);
        maxSpeed.maxJump(tick, perTick.set(0.0, 0.0, 0.0));
        includeJump(tick.vehicle().mount().gained());
        widenBy(sentTicks, sentTicks);
        int blockEffects = tick.mover() == Mover.BOAT ? ticks * ApplyPushes.BOAT_BLOCK_EFFECTS : ticks;
        for (int index = 0; index < blockEffects; index++) {
            bubbleColumn.include(tick, tick.vehicle().mount().bubbleColumns(), interpolated);
        }
        Span y = interpolated.y();
        y.include(-y.min() * tick.vehicle().mount().bounce());
        geyser.widenMounted(tick, y);
        findFall(tick);
        if (tick.vehicle().mount().certainlyFalls()) {
            limit(y, tick.vehicle().mount().highestMove());
        }
        branch.movement().include(still).add(interpolated); // the interpolation follows a tick late
        maxSpeed.lift(tick, branch);
        findMotion(tick);
    }

    // the first move it sends has those of all these ticks, each faster than the one before
    private void widenByUnsent(Tick tick, int ticks) {
        double speeds = ticks * (ticks + 1.0) / 2.0;
        double sideways = steersItself(tick.mover()) ? Math.min(speeds, maxSpeed.maxTicks(tick) * ticks) : 0.0;
        widenBy(sideways, speeds);
    }

    // Pig.getRiddenInput, Strider.getRiddenInput: always forward, without a key
    private static boolean steersItself(Mover mover) {
        return mover == Mover.PIG || mover == Mover.STRIDER;
    }

    private void findMotion(Tick tick) {
        Area interpolation = tick.vehicle().mount().interpolation();
        Area motion = tick.vehicle().mount().motion().set(interpolated);
        motion.x().add(-interpolation.x().min(), -interpolation.x().max());
        motion.y().add(-interpolation.y().min(), -interpolation.y().max());
        motion.z().add(-interpolation.z().min(), -interpolation.z().max());
        motion.include(still);
        if (tick.vehicle().mount().certainlyFalls()) {
            limit(motion.y(), tick.vehicle().mount().vertical().max());
        }
    }

    private static void findFall(Tick tick) {
        TickVehicle vehicle = tick.vehicle();
        vehicle.mount()
                .certainlyFalls(vehicle.mount().certainlyFalls()
                        && !vehicle.mount().mayBeLifted()
                        && vehicle.mount().gained().y().max() < 0.0
                        && tick.attributes().defaultDrag());
    }

    private static void limit(Span y, double max) {
        if (max < y.max()) {
            y.set(Math.min(y.min(), max), max);
        }
    }

    // Entity.move and LivingEntity.travel in those ticks, at the speed its keys can reach
    private void findGained(Tick tick, int ticks) {
        double speedTicks = Math.min(maxSpeed.maxTicks(tick), FULL_SPEED_TICKS);
        double rise = MaxVehicleVelocity.lift(tick, perTick);
        Area gained = tick.vehicle().mount().gained().set(perTick);
        gained.x().multiply(speedTicks);
        gained.y().set(perTick.y().min() * ticks, rise > 0.0 ? rise * ticks : rise);
        gained.z().multiply(speedTicks);
    }

    private void includeJump(Area gained) {
        gained.x().add(perTick.x().min(), perTick.x().max());
        gained.z().add(perTick.z().min(), perTick.z().max());
        if (perTick.y().max() > 0.0) {
            gained.y().include(perTick.y());
        }
    }

    // what the vehicle sent beside its own motion of this tick. An interpolation sends where it goes, with that motion
    // a tick late or not at all. It began before the ride, so any of its ticks may be the last
    public void interpolateRemount(Tick tick, Branch branch) {
        Area into = branch.interpolated();
        Area lastMotion = tick.vehicle().lastMotion();
        switch (tick.vehicle().interpolation().remount()) {
            case NONE -> {}
            case STARTS -> {
                includeBack(into, branch.movement());
                into.add(tick.vehicle().interpolation().movement());
            }
            case GOES_ON -> {
                if (!tick.vehicle().interpolation().ended()) {
                    includeBack(into, branch.movement());
                }
                stayed.set(tick.vehicle().interpolation().mayStop() ? into : still);
                into.add(lastMotion).include(stayed).include(still); // one that may be over
            }
            case ENDS -> into.include(lastMotion);
            case ENDED_UNCONTROLLED -> into.add(tick.vehicle().interpolation().movement());
        }
    }

    private static void includeBack(Area into, Area motion) {
        into.x().include(-motion.x().max()).include(-motion.x().min());
        into.y().include(-motion.y().max()).include(-motion.y().min());
        into.z().include(-motion.z().max()).include(-motion.z().min());
    }

    // an interpolation follows the vehicle's own motion a tick late, so its last tick moves by two
    public void interpolate(Tick tick, Branch branch) {
        Area movement = branch.movement();
        if (tick.vehicle().teleporting()) {
            interpolated.set(movement).include(still);
            movement.add(interpolated).include(still);
        }
        if (tick.vehicle().mount().unsentTicks() > 0) {
            widen(tick, branch);
        } else {
            movement.add(tick.vehicle().interpolation().movement());
        }
    }

    private void widenBy(double sideways, double upward) {
        widenBy(perTick.x(), sideways, interpolated.x());
        widenBy(perTick.y(), upward, interpolated.y());
        widenBy(perTick.z(), sideways, interpolated.z());
    }

    private static void widenBy(Span perTick, double ticks, Span interpolated) {
        interpolated.add(perTick.min() * ticks, perTick.max() * ticks);
    }
}
