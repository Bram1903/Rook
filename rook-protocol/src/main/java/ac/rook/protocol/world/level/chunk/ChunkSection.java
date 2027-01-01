/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk;

import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

public interface ChunkSection {
    int nonEmptyBlockCount();

    int fluidCount();

    PalettedContainer<BlockState> blockStates();

    @Nullable
    PalettedContainer<Biome> biomes();
}
