/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.chunk;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.level.biome.ChunkBiomes;
import ac.rook.protocol.world.level.biome.ChunkBiomesCodec;
import ac.rook.protocol.world.level.chunk.section.SectionFormats;

import java.util.List;
import java.util.Objects;

public final class ChunksBiomes extends ClientboundPacket {
    private static final ObjectField<List<ChunkBiomes>> CHUNKS = new ObjectField<>(0);

    public ChunksBiomes(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        SectionFormats formats = new SectionFormats();
        codecs.from(Release.V1_21_4, CHUNKS.as(protocol -> new ChunkBiomesCodec(formats.of(protocol))));
    }

    public List<ChunkBiomes> chunks() {
        return values.objectAt(CHUNKS);
    }

    public int chunkCount() {
        if (values.sent(CHUNKS)) {
            return ChunkBiomesCodec.count(values.sentBuffer(), values.sentStart(CHUNKS));
        }
        Object stored = values.objectOrNull(CHUNKS.index());
        return stored instanceof List<?> chunks ? chunks.size() : 0;
    }

    public ChunkPosition position(int chunk) {
        return new ChunkPosition(x(chunk), z(chunk));
    }

    public int x(int chunk) {
        Objects.checkIndex(chunk, chunkCount());
        if (values.sent(CHUNKS)) {
            Buffer buffer = values.sentBuffer();
            return ChunkBiomesCodec.x(buffer, ChunkBiomesCodec.chunkStart(buffer, values.sentStart(CHUNKS), chunk));
        }
        return values.objectAt(CHUNKS).get(chunk).position().x();
    }

    public int z(int chunk) {
        Objects.checkIndex(chunk, chunkCount());
        if (values.sent(CHUNKS)) {
            Buffer buffer = values.sentBuffer();
            return ChunkBiomesCodec.z(buffer, ChunkBiomesCodec.chunkStart(buffer, values.sentStart(CHUNKS), chunk));
        }
        return values.objectAt(CHUNKS).get(chunk).position().z();
    }
}
