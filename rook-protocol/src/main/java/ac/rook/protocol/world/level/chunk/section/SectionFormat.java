/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.section;

import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.level.biome.Biome;
import ac.rook.protocol.world.level.chunk.container.ContainerPacker;
import ac.rook.protocol.world.level.chunk.container.ContainerRules;
import ac.rook.protocol.world.level.chunk.container.value.CreatedValueIds;
import ac.rook.protocol.world.level.chunk.container.value.ValueIds;

public record SectionFormat(
        Protocol protocol,
        boolean fluidCount,
        ContainerRules states,
        ContainerRules biomes,
        ValueIds<BlockState> stateIds,
        ValueIds<Biome> biomeIds) {

    public ContainerPacker statesPacker() {
        return new ContainerPacker(states, stateIds.globalBits());
    }

    public ContainerPacker biomesPacker() {
        return new ContainerPacker(biomes, biomeIds.globalBits());
    }

    public SectionFormat stored() {
        return new SectionFormat(
                protocol, fluidCount, states, biomes, new CreatedValueIds<>(stateIds), new CreatedValueIds<>(biomeIds));
    }
}
