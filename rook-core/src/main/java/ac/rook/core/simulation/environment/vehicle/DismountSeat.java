/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.movement.teleport.Teleport;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.player.replica.vehicle.update.VehicleUpdate;
import ac.rook.core.player.replica.vehicle.update.VehicleUpdates;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.Relative;
import org.jspecify.annotations.Nullable;

final class DismountSeat {

    private final Vehicle vehicle;
    private final Positions positions;
    private final ClientTicks ticks;
    private final PossiblePosition seat = new PossiblePosition();
    private final PossiblePosition ticked = new PossiblePosition();
    private final PossiblePosition left = new PossiblePosition();
    private final PossiblePosition updated = new PossiblePosition();
    private final SeatBlocks blocks;
    private boolean inBoat;
    private boolean seated;
    private boolean stays;
    private double seatReach;

    public DismountSeat(Vehicle vehicle, Positions positions, ClientTicks ticks, SeatBlocks blocks) {
        this.vehicle = vehicle;
        this.positions = positions;
        this.ticks = ticks;
        this.blocks = blocks;
    }

    // Entity.rideTick, the rider ticks at its last seat before it follows the vehicle to the next
    private void tickBefore(@Nullable PossiblePosition next) {
        PossiblePosition last = seated ? seat : next;
        if (last != null) {
            ticked.set(last);
        }
        sit(next);
    }

    public void driving() {
        tickBefore(vehicle.drivenSeat(ticks.count()));
    }

    public void interpolated(TrackedEntity on, long tick) {
        sit(vehicle.drivenSeat(on, on.position().ridden().at(tick + 1), tick));
    }

    public void passenger(Tick tick, @Nullable TrackedEntity uncontrolled) {
        long now = ticks.count();
        tickBefore(
                uncontrolled == null
                        ? vehicle.seat(now)
                        : vehicle.drivenSeat(
                                uncontrolled, uncontrolled.position().ridden().at(now), now));
        if (seated) {
            double x = middle(seat.minX(), seat.maxX());
            double y = middle(seat.minY(), seat.maxY());
            double z = middle(seat.minZ(), seat.maxZ());
            tick.previous().position(x, y, z);
            tick.current().position(x, y, z);
        }
    }

    private void sit(@Nullable PossiblePosition newest) {
        TrackedEntity ridden = vehicle.moved();
        if (newest != null && ridden != null) {
            seat.set(newest);
            seated = true;
            inBoat = ridden.boat();
            seatReach =
                    Math.max(ridden.dimensions().sideways(), ridden.dimensions().above());
        }
    }

    public void onFoot(Tick tick, boolean dismounted) {
        Area interpolated = tick.vehicle().interpolation().movement().set(0.0, 0.0, 0.0);
        tick.vehicle().seat().bubbleColumns().clear();
        tick.vehicle().seat().motion().set(0.0, 0.0, 0.0);
        boolean leaves = dismounted && seated;
        if (leaves) {
            blocks.find(ticked);
            tick.collision().inside().include(blocks.inside());
            tick.vehicle().seat().bubbleColumns().set(blocks.columns());
        }
        tick.vehicle().seat().climbable(leaves && blocks.climbable());
        tick.vehicle().seat().inFluid(leaves && swims(tick));
        tick.vehicle().seat().besideBlock(leaves && blocks.besideBlock());
        if (leaves && acceptedOnSeat()) {
            tick.teleports().teleported(false);
        }
        if (tick.teleports().teleported() || tick.spawn().firstTick()) {
            stays = false;
        } else if (leaves) {
            includeMotions(tick.vehicle().seat().motion());
            left();
            stays = true;
        }
        tick.vehicle().dismountedEarlier(stays && !dismounted);
        if (stays) {
            startAt(left, tick, interpolated);
            stay(tick);
        }
        seated = false;
    }

    // ClientPacketListener.handleMovePlayer leaves a passenger where it is, and only then the vehicle went or was
    // removed
    private boolean acceptedOnSeat() {
        SentPosition current = positions.current();
        Teleport accepted = current.teleport();
        return current.teleported() && accepted != null && accepted.riding();
    }

    // LocalPlayer.tick, a player whose level loads does not move from there
    private void stay(Tick tick) {
        stays = tick.spawn().newPlayer();
        if (stays) {
            Location start = tick.previous();
            tick.current().position(start.x(), start.y(), start.z());
        } else {
            tick.vehicle().dismounted(true);
        }
    }

    // Entity.updateInWaterStateAndDoFluidPushing, no water in a boat above it
    private boolean swims(Tick tick) {
        return blocks.fluid() && (!inBoat || tick.vehicle().boat().underWater().canBeTrue());
    }

    public @Nullable PossiblePosition seat() {
        return seated ? left() : null;
    }

    private PossiblePosition left() {
        left.set(seat);
        VehicleUpdates updates = vehicle.updates();
        for (int index = 0; index < updates.count(); index++) {
            VehicleUpdate update = updates.get(index);
            Vector3d position = update.position();
            if (position != null && !update.applied().isFalse()) {
                left.include(updated(update, position).inflate(seatReach));
            }
        }
        return left;
    }

    private void includeMotions(Area dismountMotion) {
        VehicleUpdates updates = vehicle.updates();
        for (int index = 0; index < updates.count(); index++) {
            VehicleUpdate update = updates.get(index);
            Vector3d motion = update.motion();
            if (motion != null && update.position() != null && !update.applied().isFalse()) {
                include(dismountMotion.x(), motion.x());
                include(dismountMotion.y(), motion.y());
                include(dismountMotion.z(), motion.z());
            }
        }
    }

    private PossiblePosition updated(VehicleUpdate update, Vector3d position) {
        boolean addsX = update.relatives().contains(Relative.X);
        boolean addsY = update.relatives().contains(Relative.Y);
        boolean addsZ = update.relatives().contains(Relative.Z);
        return updated.set(
                position.x() + (addsX ? left.minX() : 0.0),
                position.y() + (addsY ? left.minY() : 0.0),
                position.z() + (addsZ ? left.minZ() : 0.0),
                position.x() + (addsX ? left.maxX() : 0.0),
                position.y() + (addsY ? left.maxY() : 0.0),
                position.z() + (addsZ ? left.maxZ() : 0.0));
    }

    private static void include(Span dismountMotion, double motion) {
        double added = dismountMotion.min() + motion;
        double addedToMax = dismountMotion.max() + motion;
        dismountMotion.include(motion).include(added).include(addedToMax);
    }

    private static void startAt(PossiblePosition seat, Tick tick, Area interpolated) {
        tick.previous()
                .position(
                        middle(seat.minX(), seat.maxX()),
                        middle(seat.minY(), seat.maxY()),
                        middle(seat.minZ(), seat.maxZ()));
        interpolated.x().add(-half(seat.minX(), seat.maxX()), half(seat.minX(), seat.maxX()));
        interpolated.y().add(-half(seat.minY(), seat.maxY()), half(seat.minY(), seat.maxY()));
        interpolated.z().add(-half(seat.minZ(), seat.maxZ()), half(seat.minZ(), seat.maxZ()));
    }

    private static double middle(double min, double max) {
        return (min + max) / 2.0;
    }

    private static double half(double min, double max) {
        return (max - min) / 2.0;
    }
}
