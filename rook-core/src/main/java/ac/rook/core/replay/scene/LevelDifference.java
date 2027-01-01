/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene;

import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.packet.ViewerUuids;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.RecordedEntity;
import ac.rook.core.replay.world.level.RecordedChunks;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.RemoveEntities;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoRemove;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockDestruction;
import ac.rook.protocol.packet.play.clientbound.world.chunk.ForgetLevelChunk;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

// what takes a client from one moment of a level to another
final class LevelDifference {

    private final SceneContext context;
    private final RecordedWorld from;
    private final RecordedWorld to;

    LevelDifference(SceneContext context, RecordedWorld from, RecordedWorld to) {
        this.context = context;
        this.from = from;
        this.to = to;
    }

    // a client has no way back from a packet that was never sent before
    boolean canBeSent() {
        return level(from).equals(level(to))
                && to.level().packets().hasKeysOf(from.level().packets())
                && to.session().packets().hasKeysOf(from.session().packets());
    }

    RecordedChunks changedChunks() {
        return to.level().chunks().changedSince(from.level().chunks());
    }

    // ClientChunkCache.drop ignores a chunk that is far from the centre, so these go ahead of a new one
    List<ClientboundPacket> forgottenChunks() {
        List<ClientboundPacket> packets = new ArrayList<>();
        for (ChunkPosition chunk :
                from.level().chunks().loaded().missingIn(to.level().chunks().loaded())) {
            ForgetLevelChunk forget = context.rookProtocol().packet(Play.Clientbound.FORGET_LEVEL_CHUNK);
            forget.position(chunk);
            packets.add(forget);
        }
        return packets;
    }

    // breaking is by the entity that breaks, and outlives it for 20 seconds
    List<ClientboundPacket> removedCracks() {
        return from.level().entities().all().stream()
                .filter(entity -> entity.type().equals(EntityType.PLAYER))
                .map(player -> removedCracks(viewerId(player)))
                .toList();
    }

    ClientboundPacket removedEntities() {
        RemoveEntities remove = context.rookProtocol().packet(Play.Clientbound.REMOVE_ENTITIES);
        remove.entityIds(IntList.of(
                from.level().entities().all().stream().mapToInt(this::viewerId).toArray()));
        return remove;
    }

    List<ClientboundPacket> removedPlayerInfos() {
        Set<UUID> removed = from.session().playerInfos().missingIn(to.session().playerInfos());
        if (removed.isEmpty()) {
            return List.of();
        }
        PlayerInfoRemove remove = context.rookProtocol().packet(Play.Clientbound.PLAYER_INFO_REMOVE);
        remove.profileIds(removed.stream().map(ViewerUuids::of).toList());
        return List.of(remove);
    }

    private int viewerId(RecordedEntity entity) {
        return context.entityIds().applyAsInt(entity.id());
    }

    private ClientboundPacket removedCracks(int breaker) {
        BlockDestruction cracks = context.rookProtocol().packet(Play.Clientbound.BLOCK_DESTRUCTION);
        cracks.entityId(breaker);
        cracks.position(new BlockPosition(0, 0, 0));
        cracks.progress(ActionPackets.NO_CRACKS);
        return cracks;
    }

    private static Optional<CommonPlayerSpawnInfo> level(RecordedWorld world) {
        return world.level()
                .spawnInfo()
                .map(info -> info.withGameMode(GameMode.ADVENTURE).withLastDeathLocation(null));
    }
}
