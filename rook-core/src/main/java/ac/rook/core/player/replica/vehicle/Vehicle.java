/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.dimensions.PoseChange;
import ac.rook.core.entity.riding.PassengerSeat;
import ac.rook.core.entity.tracker.EntityDataTracker;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.status.attributes.AppliedScale;
import ac.rook.core.player.replica.vehicle.move.SentVehicleMove;
import ac.rook.core.player.replica.vehicle.move.VehicleMoves;
import ac.rook.core.player.replica.vehicle.update.VehicleUpdates;
import ac.rook.core.state.PossibleValues;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class Vehicle implements PossibleValues<@Nullable TrackedEntity> {

    private static final int STAND_COUNTER = 20; // AbstractHorse.standIfPossible

    // Avatar.POSES, a flat pose has no point it sits on and is 0.6 higher
    private static final List<Pose> UPRIGHT = List.of(Pose.STANDING, Pose.CROUCHING);
    private static final List<Pose> FLAT = List.of(Pose.SPIN_ATTACK);

    private final SplitState<@Nullable TrackedEntity> vehicle;

    @Getter
    private final VehicleMoves moves;

    @Getter
    private final VehicleUpdates updates;

    @Getter
    private final VehicleSetback setback = new VehicleSetback();

    private final PassengerSeat uprightSeat;
    private final PassengerSeat flatSeat;
    private final PossiblePosition seats = new PossiblePosition();
    private final ProtocolUser user;
    private final boolean rearsWhileRidden;
    private @Nullable TrackedEntity newest;
    private boolean seated;

    @Getter
    @Setter
    private boolean mayBeFlat;

    public Vehicle(Transactions transactions, AppliedScale scale, ProtocolUser user) {
        this.vehicle = transactions.splitState(null);
        this.moves = new VehicleMoves(transactions);
        this.updates = new VehicleUpdates(transactions);
        this.uprightSeat = new PassengerSeat(new PlayerPoints(scale, user, UPRIGHT));
        this.flatSeat = new PassengerSeat(new PlayerPoints(scale, user, FLAT));
        this.user = user;
        this.rearsWhileRidden =
                user.protocol().isAtLeast(Release.V1_21_5) && user.protocol().isBefore(Release.V1_21_6);
    }

    public @Nullable PossiblePosition seat(long tick) {
        return seats(tick, null);
    }

    public @Nullable PossiblePosition uprightSeat(long tick) {
        seated = false;
        includeSeats(uprightSeat, tick, null);
        return seated ? seats : null;
    }

    public @Nullable PossiblePosition drivenSeat(long tick) {
        return seats(tick, moves.current());
    }

    public PossiblePosition drivenSeat(TrackedEntity on, PossiblePosition place, long tick) {
        seated = false;
        include(uprightSeat.drivenWithin(on, user.entityId(), place, tick));
        if (mayBeFlat) {
            include(flatSeat.drivenWithin(on, user.entityId(), place, tick));
        }
        return seats;
    }

    private @Nullable PossiblePosition seats(long tick, @Nullable SentVehicleMove driven) {
        seated = false;
        includeSeats(uprightSeat, tick, driven);
        if (mayBeFlat) {
            includeSeats(flatSeat, tick, driven);
        }
        return seated ? seats : null;
    }

    private void includeSeats(PassengerSeat seat, long tick, @Nullable SentVehicleMove driven) {
        for (int index = 0; index < vehicle.possibleCount(); index++) {
            TrackedEntity ridden = vehicle.possible(index);
            if (ridden != null) {
                include(
                        driven == null
                                ? seat.at(ridden, user.entityId(), tick)
                                : seat.driven(ridden, user.entityId(), driven, tick));
            }
        }
    }

    private void include(PossiblePosition position) {
        if (seated) {
            seats.include(position);
        } else {
            seats.set(position);
        }
        seated = true;
    }

    public long seatVersion() {
        long version = vehicle.changes();
        for (int index = 0; index < vehicle.possibleCount(); index++) {
            TrackedEntity ridden = vehicle.possible(index);
            version = 31 * version + (ridden == null ? 0 : ridden.riding().passengersVersion());
        }
        return version;
    }

    public TriState riding() {
        return vehicle.is(null).not();
    }

    // MultiPlayerGameMode.isServerControlledInventory
    public TriState opensInventory() {
        return vehicle.matches(ridden -> ridden != null && ridden.riding().opensInventory());
    }

    // AbstractBoat.clampRotation and Minecart.positionRider, no other vehicle rotates its rider
    public boolean mayRotateRider() {
        for (int index = 0; index < possibleCount(); index++) {
            TrackedEntity ridden = possible(index);
            if (ridden != null && (ridden.boat() || ridden.mayFollowTrack())) {
                return true;
            }
        }
        return false;
    }

    public boolean mayRide(int entity) {
        for (int index = 0; index < possibleCount(); index++) {
            TrackedEntity ridden = possible(index);
            if (ridden != null && ridden.id() == entity) {
                return true;
            }
        }
        return false;
    }

    // whether an update sent now may find the client on it. One of a vehicle just removed still moves its rider,
    // ClientPacketListener.removedPlayerVehicleId
    public boolean mayReceive(int entity) {
        return newest != null && newest.id() == entity || mayRide(entity);
    }

    public long changes() {
        return vehicle.changes();
    }

    public boolean certain() {
        return vehicle.certain();
    }

    @Override
    public int possibleCount() {
        return vehicle.possibleCount();
    }

    @Override
    public @Nullable TrackedEntity possible(int index) {
        return vehicle.possible(index);
    }

    public void ridingJump(long tick) {
        for (int index = 0; index < vehicle.possibleCount(); index++) {
            TrackedEntity ridden = vehicle.possible(index);
            if (ridden != null) {
                PoseChange change = ridden.dimensions().poseChange();
                change.animatesUntil(tick + STAND_COUNTER + EntityDataTracker.STAND_ANIM_TICKS);
                if (rearsWhileRidden) {
                    change.animatesWhileRidden(STAND_COUNTER + 1);
                }
            }
        }
    }

    public @Nullable TrackedEntity certainlyRidden() {
        return vehicle.certain() ? vehicle.possible(0) : null;
    }

    public @Nullable TrackedEntity moved() {
        for (int index = vehicle.possibleCount() - 1; index >= 0; index--) {
            TrackedEntity ridden = vehicle.possible(index);
            if (ridden != null) {
                return ridden;
            }
        }
        return newest;
    }

    public @Nullable TrackedEntity newest() {
        return newest;
    }

    void set(@Nullable TrackedEntity ridden) {
        newest = ridden;
        vehicle.set(ridden);
    }

    // LocalPlayer.tick, a position comes from a player on foot alone, and the move of a vehicle from its rider
    public void confirmByClient(boolean onFoot) {
        if (vehicle.possibleCount() == 2
                && (vehicle.possible(0) == null) != onFoot
                && (vehicle.possible(1) == null) == onFoot) {
            vehicle.confirmByClient();
        }
    }

    public long sent() {
        return vehicle.newestSet();
    }

    public void confirmByClient(long sent) {
        vehicle.confirmByClient(sent);
    }

    void mayBeSetByClient(@Nullable TrackedEntity ridden) {
        vehicle.mayBeSetByClient(ridden);
    }

    void setByClient(@Nullable TrackedEntity ridden) {
        vehicle.setByClient(ridden);
        newest = vehicle.newest();
    }
}
