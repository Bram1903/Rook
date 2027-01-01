/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.player;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.entity.RecordedEntities;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPositionRotation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerRotation;

import java.util.function.UnaryOperator;

public final class PlayerMoveTracker {

    private final LocalPlayer player;
    private final RecordedEntities entities;

    public PlayerMoveTracker(LocalPlayer player, RecordedEntities entities) {
        this.player = player;
        this.entities = entities;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Play.Serverbound.MOVE_PLAYER_POS, this::movePosition);
        listeners.listen(Play.Serverbound.MOVE_PLAYER_POS_ROT, this::movePositionRotation);
        listeners.listen(Play.Serverbound.MOVE_PLAYER_ROT, this::moveRotation);
        listeners.listen(Play.Clientbound.PLAYER_POSITION, this::playerPosition);
    }

    private void movePosition(MovePlayerPosition packet, PacketPlace place) {
        move(place, from -> from.at(packet.x(), packet.y(), packet.z()));
    }

    private void movePositionRotation(MovePlayerPositionRotation packet, PacketPlace place) {
        move(place, from -> rotated(from.at(packet.x(), packet.y(), packet.z()), packet.rotation()));
    }

    private void moveRotation(MovePlayerRotation packet, PacketPlace place) {
        move(place, from -> rotated(from, packet.rotation()));
    }

    private void playerPosition(PlayerPosition packet, PacketPlace place) {
        move(place, from -> {
            EntityPosition to =
                    from.teleported(packet.x(), packet.y(), packet.z(), packet.rotation(), packet.relatives());
            return to.withHeadYaw(to.yaw());
        });
    }

    private void move(PacketPlace by, UnaryOperator<EntityPosition> move) {
        entities.get(player.id()).ifPresent(entity -> entity.movement().move(by, move));
    }

    private static EntityPosition rotated(EntityPosition from, Rotation rotation) {
        return from.rotated(rotation).withHeadYaw(rotation.yaw());
    }
}
