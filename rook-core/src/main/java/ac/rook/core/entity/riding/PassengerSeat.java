/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.riding;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.dimensions.TrackedDimensions;
import ac.rook.core.entity.position.EntityPosition;
import ac.rook.core.entity.position.YawRange;
import ac.rook.core.entity.riding.seat.PassengerPoints;
import ac.rook.core.entity.riding.seat.SeatGeometry;
import ac.rook.core.entity.riding.seat.SeatOffset;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.replica.vehicle.move.SentVehicleMove;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.world.entity.dimensions.Seat;

import java.util.ArrayList;
import java.util.List;

public final class PassengerSeat {

    private static final int MAX_VEHICLES = 4;

    private final PassengerPoints passenger;
    private final List<SeatOffset> offsets = new ArrayList<>(1);
    private final SeatGeometry geometry = new SeatGeometry();
    private final YawRange anyYaw = new YawRange();
    private final YawRange drivenYaw = new YawRange();
    private final PossiblePosition driven = new PossiblePosition();
    private final PossiblePosition seat = new PossiblePosition();
    private int next;

    public PassengerSeat(PassengerPoints passenger) {
        this.passenger = passenger;
    }

    public PossiblePosition at(TrackedEntity on, int passengerId, long tick) {
        EntityPosition vehicle = on.position();
        if (vehicle.resolving()) {
            return dismountSeat(on, passengerId, tick);
        }
        PossiblePosition at = vehicle.at(tick);
        return geometry.place(at, offset(on, passengerId, tick), vehicle.yaws(tick), seat);
    }

    public PossiblePosition driven(TrackedEntity on, int passengerId, SentVehicleMove move, long tick) {
        driven.set(move.x(), move.y(), move.z());
        drivenYaw.set(move.yaw());
        return geometry.place(driven, offset(on, passengerId, tick), drivenYaw, seat);
    }

    public PossiblePosition drivenWithin(TrackedEntity on, int passengerId, PossiblePosition place, long tick) {
        return geometry.place(
                place, offset(on, passengerId, tick), on.position().yaws(tick), seat);
    }

    private SeatOffset offset(TrackedEntity on, int passengerId, long tick) {
        TrackedDimensions sizes = on.dimensions();
        boolean animating = sizes.poseChange().mayAnimate(tick);
        long sizesVersion = sizes.version();
        long passengersVersion = on.riding().passengerListVersion(tick);
        long passengerVersion = passenger.version();
        for (int index = 0; index < offsets.size(); index++) {
            SeatOffset offset = offsets.get(index);
            if (offset.matches(on, sizesVersion, passengersVersion, animating, passengerVersion)) {
                return offset;
            }
        }
        SeatOffset offset = nextOffset();
        offset.start(on, sizesVersion, passengersVersion, animating, passengerVersion);
        includeSeats(on, passengerId, animating, tick, offset);
        for (int index = 0; index < sizes.sizeCount(); index++) {
            passenger.includeVehicleAttachments(sizes.width(index), offset);
        }
        return offset;
    }

    private SeatOffset nextOffset() {
        if (offsets.size() < MAX_VEHICLES) {
            SeatOffset offset = new SeatOffset();
            offsets.add(offset);
            return offset;
        }
        next = (next + 1) % MAX_VEHICLES;
        return offsets.get(next);
    }

    private void includeSeats(TrackedEntity on, int passengerId, boolean animating, long tick, SeatOffset offset) {
        Riding riding = on.riding();
        boolean seated = false;
        for (int list = 0; list < riding.passengerListCount(tick); list++) {
            IntList passengers = riding.passengerList(list);
            for (int index = 0; index < passengers.size(); index++) {
                if (passengers.get(index) == passengerId) {
                    include(on, Seat.of(passenger.type(), index, passengers.size()), animating, offset);
                    seated = true;
                }
            }
        }
        if (!seated) {
            includeExtraSeats(on, animating, tick, offset);
        }
    }

    private void includeExtraSeats(TrackedEntity on, boolean animating, long tick, SeatOffset offset) {
        Riding riding = on.riding();
        for (int list = 0; list < riding.passengerListCount(tick); list++) {
            int count = riding.passengerList(list).size() + 1;
            for (int index = 0; index < count; index++) {
                include(on, Seat.of(passenger.type(), index, count), animating, offset);
            }
        }
    }

    PossiblePosition dismountSeat(TrackedEntity on, int passengerId, long tick) {
        geometry.place(on.position().currentBounds(), offset(on, passengerId, tick), anyYaw, seat);
        return seat.inflate(EntityPosition.PISTON_PUSH);
    }

    boolean intersects(TrackedEntity on, int passengerId, AxisAlignedBox box, TrackedDimensions own, long tick) {
        geometry.place(on.position().bounds(), offset(on, passengerId, tick), anyYaw, seat);
        double pushed = EntityPosition.PISTON_PUSH;
        return seat.intersects(box, pushed + own.sideways(), pushed + own.below(), pushed + own.above());
    }

    private static void include(TrackedEntity on, Seat seat, boolean animating, SeatOffset offset) {
        on.dimensions().attachments().includePassengerPoints(seat, animating, offset);
    }
}
