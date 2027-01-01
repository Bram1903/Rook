/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.entity.move;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.entity.RecordedEntities;
import ac.rook.core.replay.world.entity.RecordedEntity;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.move.RotateHead;
import ac.rook.protocol.packet.type.PacketType;

import java.util.Optional;

public final class RecordedMoveTracker {

    private final RecordedEntities entities;

    public RecordedMoveTracker(RecordedEntities entities) {
        this.entities = entities;
    }

    public void listen(PacketListeners listeners) {
        for (PacketType<? extends ClientboundPacket> type : EntityMoves.types()) {
            listeners.listen(type, this::move);
        }
        listeners.listen(Play.Clientbound.ROTATE_HEAD, this::rotateHead);
    }

    private void move(ClientboundPacket packet, PacketPlace place) {
        EntityMoves.of(packet).ifPresent(move -> apply(move, place));
    }

    private void apply(EntityMove move, PacketPlace place) {
        Optional<EntityMovement> movement = entities.get(move.entityId()).map(RecordedEntity::movement);
        if (move.rotationOnly()) {
            movement.ifPresent(entity -> entity.rotate(move.change()));
        } else {
            movement.ifPresent(entity -> entity.move(place, move.change()));
        }
    }

    private void rotateHead(RotateHead packet, PacketPlace place) {
        entities.get(packet.entityId())
                .ifPresent(entity -> entity.movement().rotate(from -> from.withHeadYaw(packet.headYaw())));
    }
}
