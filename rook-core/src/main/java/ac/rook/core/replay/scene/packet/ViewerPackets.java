/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.packet;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.RecordedEntity;
import ac.rook.core.replay.world.entity.move.EntityMove;
import ac.rook.core.replay.world.entity.move.EntityMoves;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoRemove;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;
import ac.rook.protocol.packet.play.clientbound.player.login.Login;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.packet.play.clientbound.world.effect.Explode;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.world.entity.EntityType;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class ViewerPackets {

    // every other event changes the screen or the game mode of the client that gets it
    private static final Set<GameEvent.Type> WEATHER = Set.of(
            GameEvent.Type.START_RAINING,
            GameEvent.Type.STOP_RAINING,
            GameEvent.Type.RAIN_LEVEL_CHANGE,
            GameEvent.Type.THUNDER_LEVEL_CHANGE);

    private final SceneContext context;
    private final RecordedWorld world;

    public ViewerPackets(SceneContext context, RecordedWorld world) {
        this.context = context;
        this.world = world;
    }

    public Optional<ClientboundPacket> decode(RecordedPacket packet) {
        return context.decode(packet, world) instanceof ClientboundPacket clientbound
                ? Optional.of(clientbound)
                : Optional.empty();
    }

    public Optional<ClientboundPacket> of(ClientboundPacket packet) {
        return switch (packet) {
            case Login _, Respawn _ -> Optional.empty();
            case GameEvent event -> WEATHER.contains(event.event()) ? Optional.of(event) : Optional.empty();
            case PlayerInfoUpdate update -> ViewerPlayerInfos.of(update);
            case PlayerInfoRemove remove -> ViewerPlayerInfos.of(remove);
            case AddEntity add -> addEntity(add);
            case SetEntityData data -> setEntityData(data);
            case Explode explode -> explode(explode);
            default -> movesSteeredVehicle(packet) ? Optional.empty() : mapped(packet);
        };
    }

    private Optional<ClientboundPacket> mapped(ClientboundPacket packet) {
        packet.mapEntityIds(context.entityIds());
        return Optional.of(packet);
    }

    private Optional<ClientboundPacket> addEntity(AddEntity packet) {
        UUID uuid = packet.uuid();
        if (EntityType.PLAYER.equals(packet.entityType()) && uuid != null) {
            packet.uuid(ViewerUuids.of(uuid));
        }
        return mapped(packet);
    }

    private Optional<ClientboundPacket> setEntityData(SetEntityData packet) {
        Optional<RecordedEntity> entity = world.entity(packet.entityId());
        if (entity.isEmpty()) {
            return Optional.empty();
        }
        packet.mapEntityIds(entity.get().type(), context.entityIds());
        return Optional.of(packet);
    }

    private Optional<ClientboundPacket> explode(Explode packet) {
        packet.playerKnockback(null);
        return mapped(packet);
    }

    // the viewer's client steers nothing, so the server's steps would pull the vehicle back each tick
    private boolean movesSteeredVehicle(ClientboundPacket packet) {
        Optional<RecordedEntity> vehicle = world.steeredVehicle();
        Optional<EntityMove> move = vehicle.isPresent() ? EntityMoves.of(packet) : Optional.empty();
        return move.isPresent() && move.get().entityId() == vehicle.get().id();
    }
}
