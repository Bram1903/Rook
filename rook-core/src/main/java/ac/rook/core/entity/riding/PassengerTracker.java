/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.riding;

import ac.rook.core.entity.Entities;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.tracker.PlayerContext;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.vehicle.VehicleTracker;
import ac.rook.core.player.replica.vehicle.move.SentVehicleMove;
import ac.rook.core.player.replica.vehicle.move.VehicleMoves;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.link.SetPassengers;
import ac.rook.protocol.world.entity.Attribute;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

public final class PassengerTracker {

    private static final IntList NONE = IntList.of();
    private static final double STANDING_HEIGHT = 1.8; // Avatar.DEFAULT_BB_HEIGHT

    private final RookPlayer player;
    private final Entities entities;
    private final PlayerContext playerContext;
    private final VehicleTracker playerVehicle;
    private final VehicleMoves playerMoves;
    private IntList playerPassengers = NONE;

    public PassengerTracker(RookPlayer player, PlayerContext playerContext, VehicleTracker playerVehicle) {
        this.player = player;
        this.entities = player.entities();
        this.playerContext = playerContext;
        this.playerVehicle = playerVehicle;
        this.playerMoves = player.vehicle().moves();
    }

    public void setPassengers(SetPassengers packet, AfterContext context) {
        if (player.isOwn(packet.vehicle(), context)) {
            setOnPlayer(known(packet.passengers()));
            return;
        }
        TrackedEntity vehicle = entities.entity(packet.vehicle(), context);
        if (vehicle != null) {
            set(vehicle, known(packet.passengers()));
        }
    }

    public void respawn(AfterContext context) {
        if (!context.cancelled()) {
            setOnPlayer(NONE);
        }
    }

    private void setOnPlayer(IntList passengers) {
        playerPassengers.forEach(id -> {
            TrackedEntity passenger = entities.entity(id);
            if (passenger != null && passenger.riding().ridesPlayer() && !passengers.contains(id)) {
                dismountPlayer(passenger);
            }
        });
        passengers.forEach(id -> {
            TrackedEntity passenger = entities.entity(id);
            if (passenger != null && !passenger.riding().ridesPlayer()) {
                ride(passenger, null, playerContext.tick());
                passenger.riding().ridePlayer(true);
                passenger.dimensions().passenger(true);
            }
        });
        playerPassengers = passengers;
        if (passengers.isEmpty() == player.carriesEntity().newest()) {
            player.carriesEntity().set(!passengers.isEmpty());
        }
    }

    private void dismountPlayer(TrackedEntity passenger) {
        passenger.riding().ridePlayer(false);
        passenger.dimensions().passenger(false);
        player.queueToPostPing(() -> {
            SentPosition last = player.positions().previous();
            SentPosition sent = player.positions().current();
            passenger
                    .position()
                    .placeWithin(new PossiblePosition()
                            .set(last.x(), last.y(), last.z())
                            .include(sent.x(), sent.y(), sent.z())
                            .include(sent.x(), sent.y() + standingHeight(), sent.z()));
        });
    }

    private double standingHeight() {
        return player.attributes().max(Attribute.SCALE) * STANDING_HEIGHT;
    }

    // ClientPacketListener.handleSetEntityPassengersPacket skips every other id
    private IntList known(IntList passengers) {
        int[] known = new int[passengers.size()];
        int count = 0;
        for (int index = 0; index < known.length; index++) {
            int id = passengers.get(index);
            if (id == player.user().entityId() || entities.entity(id) != null) {
                known[count++] = id;
            }
        }
        return count == known.length ? passengers : IntList.of(Arrays.copyOf(known, count));
    }

    private void set(TrackedEntity vehicle, IntList passengers) {
        int playerId = player.user().entityId();
        long tick = playerContext.tick();
        dismountOthers(vehicle, passengers, tick);
        if (!passengers.contains(playerId)) {
            playerVehicle.stopRiding(vehicle);
        }
        mountAll(vehicle, passengers, playerId, tick);
        vehicle.riding().passengers(passengers);
        vehicle.riding().rider(passengers.isEmpty() ? null : entities.entity(passengers.get(0)));
        boolean playerFirst = !passengers.isEmpty() && passengers.get(0) == playerId;
        if (!playerFirst && !passengers.isEmpty()) {
            vehicle.position().drivenByOther();
        }
        if (playerFirst && !vehicle.riding().drivenByPlayerOnServer()) {
            vehicle.position().ridden().mountSent();
        }
        if (!playerFirst && vehicle.riding().drivenByPlayerOnServer()) {
            vehicle.position().ridden().dismountSent();
        }
        vehicle.riding().drivenByPlayer(playerFirst, playerMoves);
    }

    private void dismountOthers(TrackedEntity vehicle, IntList remaining, long tick) {
        vehicle.riding().passengers().forEach(id -> {
            TrackedEntity passenger = entities.entity(id);
            boolean dismounts = passenger != null
                    && !remaining.contains(passenger.id())
                    && passenger.riding().vehicle() == vehicle;
            if (dismounts) {
                ride(passenger, null, tick);
                passenger.dimensions().passenger(false);
            }
        });
    }

    private void ride(TrackedEntity passenger, @Nullable TrackedEntity vehicle, long tick) {
        TrackedEntity left = passenger.riding().vehicle();
        passenger.riding().ride(vehicle);
        if (passenger.riding().ridesPlayer()) {
            passenger.riding().ridePlayer(false);
        }
        boolean mountedNew = vehicle != null && left != vehicle;
        if (mountedNew && rules().mountRotatesRider(vehicle.type())) {
            passenger.position().rotatedByMount();
        }
        boolean dismounted = left != null && vehicle == null;
        if (dismounted) {
            passenger.position().placeWithin(passenger.riding().dismountSeat(left, tick));
            if (left.riding().mayBeDrivenByPlayer()) {
                player.queueToPostPing(() -> dismountDriven(passenger, left));
            }
        }
    }

    // the server has the vehicle only where the player last sent it
    private void dismountDriven(TrackedEntity passenger, TrackedEntity left) {
        SentVehicleMove last = left.riding().lastMove();
        if (last != null) {
            passenger.position().placeWithin(passenger.riding().drivenSeat(left, last, playerContext.tick()));
        }
    }

    private RidingRules rules() {
        return playerContext.ridingRules();
    }

    private void mountAll(TrackedEntity vehicle, IntList passengers, int playerId, long tick) {
        passengers.forEach(id -> {
            TrackedEntity passenger = entities.entity(id);
            if (passenger != null) {
                ride(passenger, vehicle, tick);
                passenger.dimensions().passenger(true);
            } else if (id == playerId) {
                playerVehicle.startRiding(vehicle);
            }
        });
    }

    // Entity.setRemoved
    public void removed(TrackedEntity entity) {
        TrackedEntity vehicle = entity.riding().vehicle();
        if (vehicle != null) {
            set(vehicle, known(vehicle.riding().passengers()));
        }
        dismountOthers(entity, NONE, playerContext.tick());
        playerVehicle.stopRiding(entity);
        entity.riding().passengers(NONE);
        entity.riding().rider(null);
        playerPassengers = known(playerPassengers);
    }
}
