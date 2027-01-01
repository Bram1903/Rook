/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.biome;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.world.level.chunk.PalettedContainer;
import ac.rook.protocol.world.level.chunk.column.SectionBlob;
import ac.rook.protocol.world.level.chunk.container.ContainerView;
import ac.rook.protocol.world.level.chunk.container.MutableContainer;
import ac.rook.protocol.world.level.chunk.section.BiomesByEntry;
import ac.rook.protocol.world.level.chunk.section.SectionFormat;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.ObjIntConsumer;

public final class ChunkBiomes {
    private final SectionBlob sent;
    private final SectionFormat format;

    private ChunkPosition position;
    private @Nullable List<MutableContainer<Biome>> mutable;

    public ChunkBiomes(ChunkPosition position, SectionBlob sent, SectionFormat format) {
        this.sent = sent;
        this.format = format;
        this.position = position;
    }

    public ChunkPosition position() {
        return position;
    }

    public SectionBlob sentTo(SectionFormat target) {
        return new BiomesByEntry(format, target).biomes(sent);
    }

    // LevelChunk.replaceBiomes
    public void sections(int count, ObjIntConsumer<PalettedContainer<Biome>> sink) {
        Buffer buffer = sent.buffer();
        ContainerView<Biome> biomes = new ContainerView<>(format.biomes(), format.biomeIds(), buffer);
        int at = 0;
        for (int index = 0; index < count; index++) {
            at = biomes.point(buffer, at, buffer.length());
            if (at < 0) {
                throw new IllegalStateException("Cannot read the biomes of section " + index + " of " + count);
            }
            sink.accept(biomes, index);
        }
    }

    public @Nullable List<MutableContainer<Biome>> mutable() {
        return mutable;
    }
}
