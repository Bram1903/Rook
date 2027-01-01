/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.section;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.world.level.biome.Biome;
import ac.rook.protocol.world.level.chunk.PalettedContainer;
import ac.rook.protocol.world.level.chunk.column.SectionBlob;
import ac.rook.protocol.world.level.chunk.container.ContainerPacker;
import ac.rook.protocol.world.level.chunk.container.ContainerView;
import ac.rook.protocol.world.level.chunk.container.MutableContainer;
import ac.rook.protocol.world.level.chunk.container.value.ValueIds;

import java.util.Objects;

// writes sections for a client of the same protocol that has other ids for its biomes
public final class BiomesByEntry {

    private final SectionFormat from;
    private final SectionFormat to;

    public BiomesByEntry(SectionFormat from, SectionFormat to) {
        this.from = from;
        this.to = to;
    }

    public SectionBlob sections(SectionBlob sent) {
        if (!changes()) {
            return sent;
        }
        Buffer buffer = sent.buffer();
        SectionView section = new SectionView(from, buffer);
        Buffer written = new Buffer();
        int length = 0;
        int at = 0;
        int next = section.point(buffer, at, buffer.length());
        while (next > at) {
            int biomes = section.biomesStart();
            written.putBytes(length, buffer, at, biomes - at);
            length = encode(section.biomes(), written, length + biomes - at);
            at = next;
            next = section.point(buffer, at, buffer.length());
        }
        return withRest(buffer, at, written, length);
    }

    public SectionBlob biomes(SectionBlob sent) {
        if (!changes()) {
            return sent;
        }
        Buffer buffer = sent.buffer();
        ContainerView<Biome> biomes = new ContainerView<>(from.biomes(), from.biomeIds(), buffer);
        Buffer written = new Buffer();
        int length = 0;
        int at = 0;
        int next = biomes.point(buffer, at, buffer.length());
        while (next > at) {
            length = encode(biomes, written, length);
            at = next;
            next = biomes.point(buffer, at, buffer.length());
        }
        return withRest(buffer, at, written, length);
    }

    private static SectionBlob withRest(Buffer sent, int at, Buffer written, int length) {
        int rest = sent.length() - at;
        written.putBytes(length, sent, at, rest);
        return SectionBlob.copyOf(written, 0, length + rest);
    }

    private boolean changes() {
        return from.protocol().equals(to.protocol()) && !sameIds(from.biomeIds(), to.biomeIds());
    }

    private static boolean sameIds(ValueIds<Biome> from, ValueIds<Biome> to) {
        int id = 0;
        while (from.byId(id) != null && Objects.equals(from.byId(id), to.byId(id))) {
            id++;
        }
        return from.byId(id) == null && to.byId(id) == null;
    }

    // most sections have one biome
    private int encode(PalettedContainer<Biome> sent, Buffer buffer, int index) {
        ValueIds<Biome> ids = to.biomeIds();
        ContainerPacker packer = to.biomesPacker();
        if (sent.paletteKind().equals(PalettedContainer.PaletteKind.SINGLE_VALUE)) {
            return packer.encodeSingle(buffer, index, ids.idOf(ids.copyOf(sent.get(0, 0, 0))));
        }
        MutableContainer<Biome> written = MutableContainer.filled(packer, ids, 0);
        written.copyFrom(sent);
        return written.encode(buffer, index);
    }
}
