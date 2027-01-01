/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.definition.Definitions;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.level.biome.Biome;
import ac.rook.protocol.world.level.biome.BiomeDefinition;
import ac.rook.protocol.world.level.chunk.PalettedContainer;
import org.jspecify.annotations.Nullable;

import java.util.BitSet;

// Biome.getPrecipitationAt
public final class Precipitation {
    // Biome.warmEnoughToRain from 0.15, and the noise of getHeightAdjustedTemperature adds less than 0.03
    private static final float MIN_TEMPERATURE = 0.12F;

    private final ProtocolUser user;
    private final BitSet known = new BitSet();
    private final BitSet rainy = new BitSet();
    private int[] ids = new int[16];
    private @Nullable GameData readFrom;

    public Precipitation(ProtocolUser user) {
        this.user = user;
    }

    // a palette may name a biome that no cell has, which only makes a rainy one a section wider
    public boolean mayRainIn(@Nullable PalettedContainer<Biome> biomes) {
        int size = biomes == null ? 0 : biomes.paletteSize();
        if (size == 0) {
            return true;
        }
        if (ids.length < size) {
            ids = new int[size];
        }
        biomes.copyPaletteIds(ids);
        for (int index = 0; index < size; index++) {
            if (mayRain(ids[index])) {
                return true;
            }
        }
        return false;
    }

    private boolean mayRain(int id) {
        GameData data = user.data();
        if (data != readFrom) {
            readFrom = data;
            known.clear();
        }
        if (!known.get(id)) {
            known.set(id);
            rainy.set(id, mayRain(data.registry(Registries.BIOME), id));
        }
        return rainy.get(id);
    }

    private static boolean mayRain(Registry<Biome> biomes, int id) {
        Biome biome = biomes.byId(id);
        BiomeDefinition definition = biome == null ? null : biomes.definition(biome, Definitions.BIOME);
        return definition == null
                || definition.hasPrecipitation()
                        && (definition.hasTemperatureModifier() || !(definition.temperature() < MIN_TEMPERATURE));
    }
}
