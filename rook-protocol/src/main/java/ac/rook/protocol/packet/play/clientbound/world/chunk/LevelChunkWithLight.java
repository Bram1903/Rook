/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.chunk;

import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.nbt.NbtFormat;
import ac.rook.protocol.nbt.NbtLimits;
import ac.rook.protocol.nbt.RequiredTagCodec;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.dimension.DimensionTypeDefinition;
import ac.rook.protocol.world.level.chunk.ChunkSection;
import ac.rook.protocol.world.level.chunk.ChunkSectionSink;
import ac.rook.protocol.world.level.chunk.blockentity.BlockEntityInfo;
import ac.rook.protocol.world.level.chunk.blockentity.BlockEntityInfoCodec;
import ac.rook.protocol.world.level.chunk.column.SectionBlob;
import ac.rook.protocol.world.level.chunk.heightmap.HeightmapMapCodec;
import ac.rook.protocol.world.level.chunk.heightmap.HeightmapType;
import ac.rook.protocol.world.level.chunk.section.BiomesByEntry;
import ac.rook.protocol.world.level.light.LightData;
import ac.rook.protocol.world.level.light.LightDataCodec;

import java.util.List;
import java.util.Map;

public final class LevelChunkWithLight extends ClientboundPacket {
    private static final IntField CHUNK_X = new IntField(0);
    private static final IntField CHUNK_Z = new IntField(1);
    private static final NullableField<CompoundTag> HEIGHTMAP_TAG = new NullableField<>(2);
    private static final ObjectField<Map<HeightmapType, long[]>> HEIGHTMAP_MAP = new ObjectField<>(3);
    private static final NullableField<Object> SECTIONS = new NullableField<>(4);
    private static final ObjectField<List<BlockEntityInfo>> BLOCK_ENTITIES = new ObjectField<>(5);
    private static final ObjectField<LightData> LIGHT = new ObjectField<>(6);
    private static final HeightmapsOfPacket HEIGHTMAPS = new HeightmapsOfPacket(HEIGHTMAP_TAG, HEIGHTMAP_MAP);

    private final ChunkSectionsOfPacket sections = new ChunkSectionsOfPacket();

    public LevelChunkWithLight(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodecByProtocol compound = HEIGHTMAP_TAG.as(protocol -> new RequiredTagCodec<>(
                new TagCodec<>(CompoundTag.class, NbtFormat.of(protocol.protocol()), NbtLimits.PACKET)));
        FieldCodec map = HEIGHTMAP_MAP.as(new HeightmapMapCodec());
        FieldCodecByProtocol blob = new SectionBlobFieldCodecByProtocol(SECTIONS);
        FieldCodecByProtocol blockEntities =
                protocol -> BLOCK_ENTITIES.as(new ListCodec<>(BlockEntityInfoCodec.of(protocol)));
        FieldCodecByProtocol light = protocol -> LIGHT.as(LightDataCodec.of(protocol.protocol()));
        codecs.from(Release.V1_21_4, CHUNK_X.asInt(), CHUNK_Z.asInt(), compound, blob, blockEntities, light);
        codecs.from(Release.V1_21_5, CHUNK_X.asInt(), CHUNK_Z.asInt(), map, blob, blockEntities, light);
    }

    @Override
    public void writeInto(FieldValues written) {
        if (values.objectOrNull(SECTIONS.index()) instanceof SectionBlob sent
                && values.fieldCodec(SECTIONS) instanceof SectionBlobFieldCodec from
                && written.fieldCodec(SECTIONS) instanceof SectionBlobFieldCodec to) {
            written.set(SECTIONS, new BiomesByEntry(from.format(), to.format()).sections(sent));
        }
    }

    public ChunkPosition position() {
        return new ChunkPosition(x(), z());
    }

    public void position(ChunkPosition position) {
        values.set(CHUNK_X, position.x());
        values.set(CHUNK_Z, position.z());
    }

    public int x() {
        return values.intAt(CHUNK_X);
    }

    public int z() {
        return values.intAt(CHUNK_Z);
    }

    public void heightmaps(Map<HeightmapType, long[]> heightmaps) {
        HEIGHTMAPS.set(values, heightmaps);
    }

    public void sections(DimensionTypeDefinition dimension, ChunkSectionSink sink) {
        sections.walk(values, SECTIONS, dimension, sink);
    }

    public List<ChunkSection> sections(DimensionTypeDefinition dimension) {
        return sections.list(values, SECTIONS, dimension);
    }

    // whether a tag of its block entities may hold this name, found without reading one of them
    public boolean blockEntitiesName(byte[] name) {
        if (!values.sent(BLOCK_ENTITIES)) {
            return true;
        }
        return values.sentBuffer().contains(name, values.sentStart(BLOCK_ENTITIES), values.sentEnd(BLOCK_ENTITIES));
    }

    public List<BlockEntityInfo> blockEntities() {
        return values.objectAt(BLOCK_ENTITIES);
    }

    public void blockEntities(List<BlockEntityInfo> blockEntities) {
        values.set(BLOCK_ENTITIES, List.copyOf(blockEntities));
    }

    public void light(LightData light) {
        values.set(LIGHT, light);
    }
}
