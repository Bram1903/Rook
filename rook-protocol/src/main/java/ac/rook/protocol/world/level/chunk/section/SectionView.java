/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.section;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.level.biome.Biome;
import ac.rook.protocol.world.level.chunk.ChunkSection;
import ac.rook.protocol.world.level.chunk.PalettedContainer;
import ac.rook.protocol.world.level.chunk.container.ContainerView;

public final class SectionView implements ChunkSection {

    private final SectionFormat format;
    private final ContainerView<BlockState> states;
    private final ContainerView<Biome> biomes;
    private int nonEmptyBlockCount;
    private int fluidCount;
    private int biomesStart;

    public SectionView(SectionFormat format, Buffer buffer) {
        this.format = format;
        this.states = new ContainerView<>(format.states(), format.stateIds(), buffer);
        this.biomes = new ContainerView<>(format.biomes(), format.biomeIds(), buffer);
    }

    public SectionFormat format() {
        return format;
    }

    public int point(Buffer buffer, int index, int end) {
        int counts = format.fluidCount() ? 2 * Short.BYTES : Short.BYTES;
        if (end - index < counts) {
            return -1;
        }
        nonEmptyBlockCount = buffer.shortAt(index);
        fluidCount = format.fluidCount() ? buffer.shortAt(index + Short.BYTES) : 0;
        int at = states.point(buffer, index + counts, end);
        biomesStart = at;
        return at < 0 ? -1 : biomes.point(buffer, at, end);
    }

    int biomesStart() {
        return biomesStart;
    }

    @Override
    public int nonEmptyBlockCount() {
        return nonEmptyBlockCount;
    }

    @Override
    public int fluidCount() {
        return fluidCount;
    }

    @Override
    public PalettedContainer<BlockState> blockStates() {
        return states;
    }

    @Override
    public PalettedContainer<Biome> biomes() {
        return biomes;
    }
}
