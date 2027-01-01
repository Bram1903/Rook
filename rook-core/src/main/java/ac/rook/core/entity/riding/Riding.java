/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.riding;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.dimensions.TrackedDimensions;
import ac.rook.core.entity.position.YawRange;
import ac.rook.core.entity.tracker.PlayerContext;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.vehicle.move.SentVehicleMove;
import ac.rook.core.player.replica.vehicle.move.VehicleMoves;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.world.entity.EntityType;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

public final class Riding {

    private final int id;
    private final @Nullable SplitState<Boolean> drivenByPlayer;
    private final SplitState<IntList> passengers;

    @Getter
    private final boolean opensInventory;

    private final TrackedDimensions dimensions;
    private final @Nullable RiderYaws riderYaws;
    private final Transactions transactions;
    private final ClientTicks ticks;
    private @Nullable SplitState<@Nullable TrackedEntity> vehicle;
    private @Nullable PassengerSeat seat;
    private @Nullable SplitState<Boolean> onPlayer;
    private @Nullable TrackedEntity newestVehicle;
    private @Nullable Runnable vehicleListener;
    private boolean newestDriven;
    private long mountTick = Long.MIN_VALUE;
    private IntList newestPassengers = IntList.of();
    private IntList passengersBefore = IntList.of();
    private long reseatTick = Long.MIN_VALUE;
    private @Nullable VehicleMoves driverMoves;

    @Getter
    @Setter
    private boolean moveCancelled; // the last one its player sent, so the client has it elsewhere

    public Riding(PlayerContext player, EntityType type, int id, TrackedDimensions dimensions) {
        this.transactions = player.transactions();
        this.ticks = player.ticks();
        this.id = id;
        this.drivenByPlayer =
                player.ridingRules().mayHaveControllingPassenger(type) ? transactions.splitState(false) : null;
        this.passengers = transactions.splitState(newestPassengers);
        this.opensInventory = player.ridingRules().opensInventory(type);
        this.dimensions = dimensions;
        this.riderYaws = RiderYaws.followsRiderYaw(type) ? new RiderYaws(transactions) : null;
    }

    public boolean vehicleCertain() {
        return (vehicle == null || vehicle.certain()) && !mayRidePlayer();
    }

    public boolean certainlyRides(TrackedEntity other) {
        return vehicle != null && vehicle.certain() && vehicle.possible(0) == other;
    }

    public boolean mayRidePlayer() {
        return onPlayer != null && onPlayer.is(true).canBeTrue();
    }

    public void onVehicleChange(@Nullable Runnable listener) {
        vehicleListener = listener;
    }

    public boolean mayRide() {
        return vehicle != null && (newestVehicle != null || !vehicle.newestConfirmed());
    }

    public boolean mayStandAlone() {
        return vehicle == null || vehicle.is(null).canBeTrue();
    }

    // Entity.startRiding leaves it where it is, for its vehicle to move in the tick of that
    public boolean mayStandIn(long tick) {
        return tick <= mountTick || mayStandAlone();
    }

    public boolean mayBeDrivenByPlayer() {
        return drivenByPlayer != null && drivenByPlayer.is(true).canBeTrue();
    }

    // by the time what is sent now arrives, behind a mount the client is yet to receive
    public boolean mayBeDrivenOnArrival() {
        return drivenByPlayer != null && (mayBeDrivenByPlayer() || !drivenByPlayer.newestConfirmed());
    }

    // also while the client has not received the mount
    public boolean drivenByPlayerOnServer() {
        return newestDriven;
    }

    public boolean mayBeUncontrolled() {
        return drivenByPlayer == null || drivenByPlayer.is(false).canBeTrue();
    }

    public @Nullable VehicleMoves drivingMoves() {
        VehicleMoves moves = driverMoves;
        if (moves == null || !mayBeDrivenByPlayer()) {
            return null;
        }
        SentVehicleMove last = moves.previous();
        boolean movesThis = last.sent() || last.vehicle() == id;
        return movesThis ? moves : null;
    }

    public @Nullable SentVehicleMove firstMove() {
        VehicleMoves moves = driverMoves;
        if (moves == null || !mayBeDrivenByPlayer()) {
            return null;
        }
        SentVehicleMove first = moves.current();
        return first.sent() && first.vehicle() == id ? first : null;
    }

    public YawRange riderYaws(YawRange own, long tick) {
        return riderYaws != null ? riderYaws.of(own, tick) : own;
    }

    public void seatsInto(PossiblePosition into, boolean holdsStanding, long tick) {
        boolean include = holdsStanding;
        for (int index = 0; vehicle != null && index < vehicle.possibleCount(); index++) {
            TrackedEntity on = vehicle.possible(index);
            if (on == null) {
                continue;
            }
            PossiblePosition sat = seat().at(on, id, tick);
            if (include) {
                into.include(sat);
            } else {
                into.set(sat);
            }
            include = true;
        }
    }

    public boolean seatIntersects(AxisAlignedBox box, long tick) {
        for (int index = 0; vehicle != null && index < vehicle.possibleCount(); index++) {
            TrackedEntity on = vehicle.possible(index);
            if (on != null && seat().intersects(on, id, box, dimensions, tick)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    TrackedEntity vehicle() {
        return newestVehicle;
    }

    void ride(@Nullable TrackedEntity vehicle) {
        if (vehicle != newestVehicle) {
            if (newestVehicle == null) {
                transactions.queueToPostPing(() -> mountTick = ticks.count() + 1);
            }
            if (this.vehicle == null) {
                this.vehicle = transactions.splitState(null);
            }
            newestVehicle = vehicle;
            this.vehicle.set(vehicle);
            if (vehicleListener != null) {
                vehicleListener.run();
            }
        }
    }

    boolean ridesPlayer() {
        return onPlayer != null && onPlayer.newest();
    }

    void ridePlayer(boolean rides) {
        if (onPlayer == null) {
            onPlayer = transactions.splitState(false);
        }
        onPlayer.set(rides);
    }

    IntList passengers() {
        return newestPassengers;
    }

    void passengers(IntList passengers) {
        if (!passengers.equals(newestPassengers)) {
            IntList before = newestPassengers;
            transactions.queueToPostPing(() -> {
                passengersBefore = before;
                reseatTick = ticks.count() + 1;
            });
            newestPassengers = passengers;
            this.passengers.set(passengers);
        }
    }

    // Entity.positionRider moves who stays on to its new seat only in the tick after the pick
    private boolean maySitAsBefore(long tick) {
        return tick <= reseatTick;
    }

    int passengerListCount(long tick) {
        return passengers.possibleCount() + (maySitAsBefore(tick) ? 1 : 0);
    }

    IntList passengerList(int index) {
        return index < passengers.possibleCount() ? passengers.possible(index) : passengersBefore;
    }

    long passengerListVersion(long tick) {
        return 2 * passengersVersion() + (maySitAsBefore(tick) ? 1 : 0);
    }

    public long passengersVersion() {
        return passengers.changes();
    }

    public long movesSent() {
        return driverMoves != null ? driverMoves.sent() : 0L;
    }

    public @Nullable SentVehicleMove lastMove() {
        return driverMoves != null ? ofThis(driverMoves.current()) : null;
    }

    public @Nullable SentVehicleMove moveBefore() {
        return driverMoves != null ? ofThis(driverMoves.previous()) : null;
    }

    private @Nullable SentVehicleMove ofThis(SentVehicleMove move) {
        return move.vehicle() == id ? move : null;
    }

    void drivenByPlayer(boolean playerFirst, VehicleMoves moves) {
        driverMoves = moves;
        if (drivenByPlayer != null && playerFirst != newestDriven) {
            newestDriven = playerFirst;
            drivenByPlayer.set(playerFirst);
        }
    }

    void rider(@Nullable TrackedEntity rider) {
        if (riderYaws != null) {
            riderYaws.rider(rider);
        }
    }

    private PassengerSeat seat() {
        if (seat == null) {
            seat = new PassengerSeat(dimensions.attachments());
        }
        return seat;
    }

    PossiblePosition drivenSeat(TrackedEntity on, SentVehicleMove move, long tick) {
        return seat().driven(on, id, move, tick);
    }

    PossiblePosition dismountSeat(TrackedEntity on, long tick) {
        return seat().dismountSeat(on, id, tick);
    }
}
