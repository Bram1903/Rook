/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.block;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.nbt.NbtFormat;
import ac.rook.protocol.nbt.NbtLimits;
import ac.rook.protocol.nbt.RequiredTagCodec;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.entity.BlockEntityType;
import org.jspecify.annotations.Nullable;

public final class BlockEntityData extends ClientboundPacket {
    private static final ObjectField<BlockPosition> POSITION = new ObjectField<>(0);
    private static final NullableField<BlockEntityType> BLOCK_ENTITY_TYPE = new NullableField<>(1);
    private static final NullableField<CompoundTag> TAG = new NullableField<>(2);

    public BlockEntityData(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodecByProtocol position = POSITION.as(new BlockPositionCodec());
        codecs.from(
                Release.V1_21_4,
                position,
                BLOCK_ENTITY_TYPE.as(new RegistryEntryCodecByProtocol<>(Registries.BLOCK_ENTITY_TYPE)),
                TAG.as(BlockEntityData::requiredTag));
    }

    private static Codec<CompoundTag> requiredTag(ProtocolIds protocol) {
        return new RequiredTagCodec<>(
                new TagCodec<>(CompoundTag.class, NbtFormat.of(protocol.protocol()), NbtLimits.TRUSTED));
    }

    public BlockPosition position() {
        return values.objectAt(POSITION);
    }

    public @Nullable CompoundTag tag() {
        return values.nullableAt(TAG);
    }

    public void tag(CompoundTag tag) {
        values.set(TAG, tag);
    }

    public int x() {
        return values.blockCoordinateAt(POSITION, Axis.X);
    }

    public int z() {
        return values.blockCoordinateAt(POSITION, Axis.Z);
    }
}
