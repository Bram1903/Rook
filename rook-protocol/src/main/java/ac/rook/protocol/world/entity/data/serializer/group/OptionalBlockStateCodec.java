/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer.group;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.world.block.BlockState;
import org.jspecify.annotations.Nullable;

// 0 says there is none, and an id vanilla does not know reads as air
public final class OptionalBlockStateCodec implements NullableCodec<BlockState> {
    private static final NumberCodec ID = new VarIntCodec();
    private static final int NONE = 0;

    private final Codec<BlockState> state;
    private final @Nullable BlockState unknown;

    public OptionalBlockStateCodec(Codec<BlockState> state, @Nullable BlockState unknown) {
        this.state = state;
        this.unknown = unknown;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return ID.skip(buffer, index, end);
    }

    @Override
    public @Nullable BlockState decode(Buffer buffer, int index) {
        if (ID.decode(buffer, index) == NONE) {
            return null;
        }
        if (unknown != null && state.skip(buffer, index, buffer.length()) < 0) {
            return unknown;
        }
        return state.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, @Nullable BlockState value) {
        return value == null ? ID.encode(buffer, index, NONE) : state.encode(buffer, index, value);
    }
}
