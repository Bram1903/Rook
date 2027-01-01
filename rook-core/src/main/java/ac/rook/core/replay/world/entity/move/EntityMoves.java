/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.entity.move;

import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.move.EntityPositionSync;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveEntityPosition;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveEntityPositionRotation;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveEntityRotation;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveMinecartAlongTrack;
import ac.rook.protocol.packet.play.clientbound.entity.move.TeleportEntity;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.world.entity.movement.MinecartStep;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;

// which entity a packet of the server moves, and how
public final class EntityMoves {

    private static final Map<PacketType<? extends ClientboundPacket>, Function<ClientboundPacket, EntityMove>> BY_TYPE =
            new HashMap<>();

    static {
        put(Play.Clientbound.MOVE_ENTITY_POS, EntityMoves::position);
        put(Play.Clientbound.MOVE_ENTITY_POS_ROT, EntityMoves::positionRotation);
        put(Play.Clientbound.MOVE_ENTITY_ROT, EntityMoves::rotation);
        put(Play.Clientbound.MOVE_MINECART_ALONG_TRACK, EntityMoves::minecart);
        put(Play.Clientbound.ENTITY_POSITION_SYNC, EntityMoves::sync);
        put(Play.Clientbound.TELEPORT_ENTITY, EntityMoves::teleport);
    }

    private EntityMoves() {}

    public static Optional<EntityMove> of(ClientboundPacket packet) {
        Function<ClientboundPacket, EntityMove> move = BY_TYPE.get(packet.type());
        return move != null ? Optional.of(move.apply(packet)) : Optional.empty();
    }

    static Set<PacketType<? extends ClientboundPacket>> types() {
        return BY_TYPE.keySet();
    }

    @SuppressWarnings("unchecked") // a packet's type names its class
    private static <P extends ClientboundPacket> void put(PacketType<P> type, Function<P, EntityMove> move) {
        BY_TYPE.put(type, packet -> move.apply((P) packet));
    }

    private static EntityMove position(MoveEntityPosition packet) {
        return EntityMove.moved(
                packet.entityId(), from -> from.moved(packet.deltaX(), packet.deltaY(), packet.deltaZ()));
    }

    private static EntityMove positionRotation(MoveEntityPositionRotation packet) {
        return EntityMove.moved(
                packet.entityId(),
                from -> from.moved(packet.deltaX(), packet.deltaY(), packet.deltaZ())
                        .rotated(packet.rotation()));
    }

    private static EntityMove rotation(MoveEntityRotation packet) {
        return EntityMove.rotated(packet.entityId(), from -> from.rotated(packet.rotation()));
    }

    private static EntityMove minecart(MoveMinecartAlongTrack packet) {
        if (packet.steps().isEmpty()) {
            return EntityMove.rotated(packet.entityId(), UnaryOperator.identity());
        }
        MinecartStep last = packet.steps().getLast();
        Vector3d to = last.position();
        return EntityMove.moved(
                packet.entityId(), from -> from.at(to.x(), to.y(), to.z()).rotated(last.rotation()));
    }

    private static EntityMove sync(EntityPositionSync packet) {
        return EntityMove.moved(
                packet.entityId(),
                from -> from.at(packet.x(), packet.y(), packet.z()).rotated(packet.rotation()));
    }

    private static EntityMove teleport(TeleportEntity packet) {
        return EntityMove.moved(
                packet.entityId(),
                from -> from.teleported(packet.x(), packet.y(), packet.z(), packet.rotation(), packet.relatives()));
    }
}
