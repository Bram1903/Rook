/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.blockentity;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.nbt.NbtFormat;
import ac.rook.protocol.nbt.NbtLimits;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.world.block.entity.BlockEntityType;

import java.util.Objects;

public final class BlockEntityInfoCodec implements Codec<BlockEntityInfo> {
    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final int NIBBLE = 4;
    private static final int NIBBLE_MASK = 0xF;

    private final Registry<BlockEntityType> types;
    private final TagCodec<CompoundTag> tag;

    private BlockEntityInfoCodec(Registry<BlockEntityType> types, TagCodec<CompoundTag> tag) {
        this.types = types;
        this.tag = tag;
    }

    public static BlockEntityInfoCodec of(ProtocolIds protocol) {
        return new BlockEntityInfoCodec(
                protocol.registries().registry(Registries.BLOCK_ENTITY_TYPE),
                new TagCodec<>(CompoundTag.class, NbtFormat.of(protocol.protocol()), NbtLimits.PACKET));
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = index + Byte.BYTES + Short.BYTES;
        if (at > end) {
            return -1;
        }
        int next = VAR_INT.skip(buffer, at, end);
        if (next < 0 || types.byId((int) VAR_INT.decode(buffer, at)) == null) {
            return -1;
        }
        return tag.skip(buffer, next, end);
    }

    @Override
    public BlockEntityInfo decode(Buffer buffer, int index) {
        int packed = buffer.byteAt(index);
        int y = buffer.shortAt(index + Byte.BYTES);
        int at = index + Byte.BYTES + Short.BYTES;
        BlockEntityType type = Objects.requireNonNull(types.byId((int) VAR_INT.decode(buffer, at)));
        at = VAR_INT.skip(buffer, at, buffer.length());
        BlockPosition position = new BlockPosition((packed >> NIBBLE) & NIBBLE_MASK, y, packed & NIBBLE_MASK);
        return new BlockEntityInfo(position, type, tag.decode(buffer, at));
    }

    @Override
    public int encode(Buffer buffer, int index, BlockEntityInfo value) {
        BlockEntityType type = value.blockEntityType();
        int id = types.idOf(type);
        if (id < 0) {
            throw new IllegalArgumentException("No id for block entity type " + type + " in this release");
        }
        BlockPosition position = value.position();
        buffer.putByte(index, ((position.x() & NIBBLE_MASK) << NIBBLE) | (position.z() & NIBBLE_MASK));
        buffer.putShort(index + Byte.BYTES, position.y());
        int at = VAR_INT.encode(buffer, index + Byte.BYTES + Short.BYTES, id);
        return tag.encode(buffer, at, value.tag());
    }
}
