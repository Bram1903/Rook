/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.level;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockEntityData;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockEvent;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockUpdate;
import ac.rook.protocol.packet.play.clientbound.world.block.SectionBlocksUpdate;
import ac.rook.protocol.packet.play.clientbound.world.chunk.ChunksBiomes;
import ac.rook.protocol.packet.play.clientbound.world.chunk.ForgetLevelChunk;
import ac.rook.protocol.packet.play.clientbound.world.chunk.LevelChunkWithLight;
import ac.rook.protocol.packet.play.clientbound.world.chunk.SetChunkCacheCenter;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.world.block.BlockType;

import java.util.Set;

public final class ChunkTracker {

    private static final int MAX_PUSH = 13; // PistonStructureResolver.MAX_PUSH_DEPTH and the head
    private static final Set<BlockType> PISTONS = Set.of(BlockType.PISTON, BlockType.STICKY_PISTON);

    private final RecordedChunks chunks;

    public ChunkTracker(RecordedChunks chunks) {
        this.chunks = chunks;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Play.Clientbound.SET_CHUNK_CACHE_CENTER, this::setChunkCacheCenter);
        listeners.listen(Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT, this::levelChunkWithLight);
        listeners.listen(Play.Clientbound.FORGET_LEVEL_CHUNK, this::forgetLevelChunk);
        listeners.listen(Play.Clientbound.BLOCK_UPDATE, this::blockUpdate);
        listeners.listen(Play.Clientbound.SECTION_BLOCKS_UPDATE, this::sectionBlocksUpdate);
        listeners.listen(Play.Clientbound.BLOCK_ENTITY_DATA, this::blockEntityData);
        listeners.listen(Play.Clientbound.CHUNKS_BIOMES, this::chunksBiomes);
        listeners.listen(Play.Clientbound.BLOCK_EVENT, this::blockEvent);
    }

    private void setChunkCacheCenter(SetChunkCacheCenter packet, PacketPlace place) {
        chunks.center().set(packet.type(), place);
    }

    private void levelChunkWithLight(LevelChunkWithLight packet, PacketPlace place) {
        chunks.loaded().put(packet.position(), LastPackets.of(packet.type(), place));
        chunks.pushes().remove(packet.position());
    }

    private void forgetLevelChunk(ForgetLevelChunk packet, PacketPlace place) {
        chunks.loaded().remove(packet.position());
        chunks.pushes().remove(packet.position());
    }

    private void blockUpdate(BlockUpdate packet, PacketPlace place) {
        changeBlock(Play.Clientbound.BLOCK_UPDATE, packet.position(), place);
    }

    private void sectionBlocksUpdate(SectionBlocksUpdate packet, PacketPlace place) {
        for (int change = 0; change < packet.changeCount(); change++) {
            changeBlock(Play.Clientbound.BLOCK_UPDATE, packet.position(change), place);
        }
    }

    private void blockEntityData(BlockEntityData packet, PacketPlace place) {
        changeBlock(packet.type(), packet.position(), place);
    }

    private void chunksBiomes(ChunksBiomes packet, PacketPlace place) {
        for (int chunk = 0; chunk < packet.chunkCount(); chunk++) {
            chunks.loaded().change(packet.position(chunk), PacketKey.whole(packet.type()), place);
        }
    }

    private void blockEvent(BlockEvent packet, PacketPlace place) {
        if (!PISTONS.contains(packet.blockType())) {
            return;
        }
        for (int x = packet.x() - MAX_PUSH >> 4; x <= packet.x() + MAX_PUSH >> 4; x++) {
            for (int z = packet.z() - MAX_PUSH >> 4; z <= packet.z() + MAX_PUSH >> 4; z++) {
                chunks.pushes().put(new ChunkPosition(x, z), LastPackets.of(packet.type(), place));
            }
        }
    }

    private void changeBlock(PacketType<?> type, BlockPosition block, PacketPlace place) {
        chunks.loaded().change(ChunkPosition.containing(block), new PacketKey(type, block), place);
    }
}
