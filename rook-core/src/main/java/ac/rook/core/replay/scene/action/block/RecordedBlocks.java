/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.block;

import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.PacketCache;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockUpdate;
import ac.rook.protocol.packet.play.clientbound.world.block.SectionBlocksUpdate;
import ac.rook.protocol.packet.play.clientbound.world.chunk.LevelChunkWithLight;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.dimension.DimensionTypeDefinition;
import ac.rook.protocol.world.level.chunk.ChunkSection;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public final class RecordedBlocks {

    private static final int SECTION_SIZE = 16;

    private final RecordingSource source;
    private final RecordedWorld world;
    private final PacketCache<PacketBlocks> changes;

    public RecordedBlocks(SceneContext context, RecordedWorld world) {
        this.source = context.source();
        this.world = world;
        this.changes = new PacketCache<>(context, world, this::change);
    }

    // empty where no chunk is loaded, and where a part of the recording before it is lost. A chunk does not have its
    // height, and the respawn into its dimension may be in that part
    public Optional<BlockState> at(BlockPosition block) {
        return world.level()
                .chunks()
                .loaded()
                .get(ChunkPosition.containing(block))
                .flatMap(chunk -> chunk.get(new PacketKey(Play.Clientbound.BLOCK_UPDATE, block))
                        .or(() -> chunk.get(PacketKey.whole(Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT))))
                .filter(place -> !source.damagedBefore(place))
                .map(place -> changes.at(place).at(block));
    }

    private PacketBlocks change(Packet packet) {
        return switch (packet) {
            case BlockUpdate update -> _ -> update.blockState();
            case SectionBlocksUpdate update -> block -> changed(update, block);
            case LevelChunkWithLight chunk -> chunk(chunk);
            default -> throw new IllegalArgumentException("No blocks in " + packet.type());
        };
    }

    private static @Nullable BlockState changed(SectionBlocksUpdate update, BlockPosition block) {
        BlockState changed = null;
        for (int change = 0; change < update.changeCount(); change++) {
            if (update.position(change).equals(block)) {
                changed = update.blockState(change);
            }
        }
        return changed;
    }

    private PacketBlocks chunk(LevelChunkWithLight packet) {
        DimensionTypeDefinition dimension = world.level().dimensionType(world.data());
        if (dimension == null) {
            return _ -> null;
        }
        List<ChunkSection> sections = packet.sections(dimension);
        return block -> {
            int section = Math.floorDiv(block.y() - dimension.minY(), SECTION_SIZE);
            return section < 0 || section >= sections.size()
                    ? null
                    : sections.get(section)
                            .blockStates()
                            .get(
                                    block.x() & SECTION_SIZE - 1,
                                    block.y() & SECTION_SIZE - 1,
                                    block.z() & SECTION_SIZE - 1);
        };
    }

    @FunctionalInterface
    private interface PacketBlocks {

        @Nullable
        BlockState at(BlockPosition block);
    }
}
