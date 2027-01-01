/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.biome;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.packet.play.clientbound.world.chunk.SectionBlobFieldCodec;
import ac.rook.protocol.world.level.chunk.column.SectionBlob;
import ac.rook.protocol.world.level.chunk.container.MutableContainer;
import ac.rook.protocol.world.level.chunk.container.value.ValueIds;
import ac.rook.protocol.world.level.chunk.section.SectionFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ChunkBiomesCodec implements Codec<List<ChunkBiomes>> {
    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final long INT_MASK = 0xFFFFFFFFL;

    private final SectionFormat format;

    public ChunkBiomesCodec(SectionFormat format) {
        this.format = format;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long count = VAR_INT.decode(buffer, index);
        if (count < 0 || count > end - at) {
            return -1;
        }
        for (long chunk = 0; chunk < count && at >= 0; chunk++) {
            at = end - at < Long.BYTES ? -1 : SectionBlobFieldCodec.skipBlob(buffer, at + Long.BYTES, end);
        }
        return at;
    }

    public static int count(Buffer buffer, int index) {
        return (int) VAR_INT.decode(buffer, index);
    }

    public static int chunkStart(Buffer buffer, int index, int chunk) {
        int at = VAR_INT.skip(buffer, index, buffer.length());
        for (int skipped = 0; skipped < chunk; skipped++) {
            at = SectionBlobFieldCodec.skipBlob(buffer, at + Long.BYTES, buffer.length());
        }
        return at;
    }

    public static ChunkPosition position(Buffer buffer, int chunkStart) {
        return new ChunkPosition(x(buffer, chunkStart), z(buffer, chunkStart));
    }

    public static int x(Buffer buffer, int chunkStart) {
        return (int) (buffer.longAt(chunkStart) & INT_MASK);
    }

    public static int z(Buffer buffer, int chunkStart) {
        return (int) (buffer.longAt(chunkStart) >>> Integer.SIZE);
    }

    @Override
    public List<ChunkBiomes> decode(Buffer buffer, int index) {
        int count = count(buffer, index);
        List<ChunkBiomes> chunks = new ArrayList<>(count);
        int at = VAR_INT.skip(buffer, index, buffer.length());
        for (int chunk = 0; chunk < count; chunk++) {
            int blob = at + Long.BYTES;
            int start = VAR_INT.skip(buffer, blob, buffer.length());
            int end = SectionBlobFieldCodec.skipBlob(buffer, blob, buffer.length());
            chunks.add(new ChunkBiomes(position(buffer, at), SectionBlob.copyOf(buffer, start, end), format));
            at = end;
        }
        return chunks;
    }

    @Override
    public int encode(Buffer buffer, int index, List<ChunkBiomes> value) {
        int at = VAR_INT.encode(buffer, index, value.size());
        for (ChunkBiomes chunk : value) {
            ChunkPosition position = chunk.position();
            buffer.putLong(at, (position.x() & INT_MASK) | ((position.z() & INT_MASK) << Integer.SIZE));
            at += Long.BYTES;
            List<MutableContainer<Biome>> mutable = chunk.mutable();
            if (mutable == null) {
                Buffer sent = chunk.sentTo(format).buffer();
                at = SectionBlobFieldCodec.writeBlob(buffer, at, sent, sent.length());
            } else {
                Buffer data = new Buffer();
                int length = 0;
                for (int section = 0; section < mutable.size(); section++) {
                    length = written(mutable.get(section)).encode(data, length);
                }
                at = SectionBlobFieldCodec.writeBlob(buffer, at, data, length);
            }
        }
        return at;
    }

    private MutableContainer<Biome> written(MutableContainer<Biome> biomes) {
        ValueIds<Biome> ids = Objects.requireNonNull(format.biomeIds());
        return biomes.ids().equals(ids) ? biomes : biomes.in(format.biomesPacker(), ids);
    }
}
