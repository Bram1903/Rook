/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world;

import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.chunk.LevelChunkWithLight;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.definition.Definitions;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.dimension.DimensionTypeDefinition;
import ac.rook.protocol.world.level.chunk.ChunkSection;
import ac.rook.protocol.world.level.light.LightData;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

// chunk packets of one release made through the library as a server makes them, and the overworld they are read in
public final class TestChunks {

    private final GameData data;
    private final DimensionTypeDefinition overworld;

    public TestChunks(GameData data) {
        this.data = data;
        this.overworld = Objects.requireNonNull(data.registry(Registries.DIMENSION_TYPE)
                .definition(DimensionType.OVERWORLD, Definitions.DIMENSION_TYPE));
    }

    public DimensionTypeDefinition overworld() {
        return overworld;
    }

    public BlockState state(BlockType type) {
        return Objects.requireNonNull(data.blockStates().defaultState(type));
    }

    public int id(BlockType type) {
        return data.blockStates().idOf(state(type));
    }

    // a chunk of air but for what fill sets on its sections, from the lowest
    public void fill(LevelChunkWithLight chunk, int x, int z, Consumer<List<ChunkSection>> fill) {
        chunk.position(new ChunkPosition(x, z));
        chunk.heightmaps(Map.of());
        fill.accept(chunk.sections(overworld));
        chunk.blockEntities(List.of());
        chunk.light(LightData.EMPTY);
    }

    // the packet as the client's connection reads it: a view of its bytes
    public LevelChunkWithLight sent(RookProtocol rookProtocol, int x, int z, Consumer<List<ChunkSection>> fill) {
        LevelChunkWithLight made = rookProtocol.packet(Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT);
        fill(made, x, z, fill);
        return rookProtocol
                .codec()
                .decode(
                        data,
                        Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT,
                        rookProtocol.codec().encode(data, made));
    }
}
