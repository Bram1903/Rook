/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.container.value;

import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

public final class BiomeIds implements ValueIds<Biome> {
    private final Registry<Biome> biomes;
    private final int globalBits;

    public BiomeIds(Registry<Biome> biomes) {
        this.biomes = biomes;
        this.globalBits = Integer.SIZE - Integer.numberOfLeadingZeros(Math.max(biomes.size(), 1) - 1);
    }

    @Override
    public @Nullable Biome byId(int id) {
        return biomes.byId(id);
    }

    @Override
    public int idOf(Biome value) {
        return biomes.idOf(value);
    }

    @Override
    public Biome fallback() {
        return Biome.PLAINS;
    }

    // a biome the client does not have mostly changes colors
    @Override
    public Biome copyOf(Biome value) {
        return biomes.contains(value) ? value : fallback();
    }

    @Override
    public int globalBits() {
        return globalBits;
    }
}
