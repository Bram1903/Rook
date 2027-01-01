/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.player;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.entity.RecordedEntities;
import ac.rook.core.replay.world.entity.RecordedEntity;
import ac.rook.core.replay.world.entity.move.EntityMovement;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.link.SetPassengers;
import ac.rook.protocol.packet.play.clientbound.entity.move.ClientboundMoveVehicle;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.RemoveEntities;
import ac.rook.protocol.packet.play.serverbound.vehicle.ServerboundMoveVehicle;

import java.util.Optional;
import java.util.function.UnaryOperator;

public final class RidingTracker {

    private final LocalPlayer player;
    private final RecordedEntities entities;

    public RidingTracker(LocalPlayer player, RecordedEntities entities) {
        this.player = player;
        this.entities = entities;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Play.Clientbound.SET_PASSENGERS, this::setPassengers);
        listeners.listen(Play.Clientbound.REMOVE_ENTITIES, this::removeEntities);
        listeners.listen(Play.Serverbound.MOVE_VEHICLE, this::moveVehicle);
        listeners.listen(Play.Clientbound.MOVE_VEHICLE, this::moveVehicle);
    }

    private void setPassengers(SetPassengers packet, PacketPlace place) {
        boolean mounted = packet.passengers().contains(player.id());
        if (mounted == player.rides(packet.vehicle())) {
            return;
        }
        vehicle().ifPresent(EntityMovement::release);
        player.dismount();
        if (mounted) {
            player.ride(packet.vehicle());
        }
    }

    private void removeEntities(RemoveEntities packet, PacketPlace place) {
        if (packet.entityIds().contains(player.vehicleId())) {
            player.dismount();
        }
    }

    private void moveVehicle(ServerboundMoveVehicle packet, PacketPlace place) {
        steer(place, from -> from.at(packet.x(), packet.y(), packet.z()).rotated(packet.rotation()));
    }

    private void moveVehicle(ClientboundMoveVehicle packet, PacketPlace place) {
        steer(place, from -> from.at(packet.x(), packet.y(), packet.z()).rotated(packet.rotation()));
    }

    private void steer(PacketPlace by, UnaryOperator<EntityPosition> move) {
        vehicle().ifPresent(movement -> movement.steer(by, move));
    }

    private Optional<EntityMovement> vehicle() {
        return entities.get(player.vehicleId()).map(RecordedEntity::movement);
    }
}
