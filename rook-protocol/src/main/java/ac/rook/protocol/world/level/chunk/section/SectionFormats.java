/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.section;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.level.chunk.container.ContainerRules;
import ac.rook.protocol.world.level.chunk.container.value.BiomeIds;
import ac.rook.protocol.world.level.chunk.container.value.BlockStateIds;
import ac.rook.protocol.world.level.chunk.storage.LongPacking;

public final class SectionFormats {

    private static final int BLOCK_AXIS_BITS = 4;
    private static final int SMALLEST_BLOCK_PALETTE = 4;
    private static final int LARGEST_PALETTE = 8;

    public SectionFormat of(ProtocolIds ids) {
        Protocol protocol = ids.protocol();
        boolean longCount = protocol.isBefore(Release.V1_21_5);
        LongPacking packing = new LongPacking();
        ContainerRules states =
                new ContainerRules(BLOCK_AXIS_BITS, SMALLEST_BLOCK_PALETTE, LARGEST_PALETTE, longCount, packing);
        // from 26.4 each block has its biome, and before it each cell of four blocks
        ContainerRules biomes = protocol.isAtLeast(Release.V26_4)
                ? new ContainerRules(BLOCK_AXIS_BITS, 1, LARGEST_PALETTE, longCount, packing)
                : new ContainerRules(2, 1, 3, longCount, packing);
        return new SectionFormat(
                protocol,
                protocol.isAtLeast(Release.V26_1),
                states,
                biomes,
                new BlockStateIds(ids.blockStates(), globalBits(ids)),
                new BiomeIds(ids.registries().registry(Registries.BIOME)));
    }

    private static int globalBits(ProtocolIds ids) {
        return Integer.SIZE - Integer.numberOfLeadingZeros(ids.blockStates().size() - 1);
    }
}
