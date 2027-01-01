/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.direction;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.direction.Direction;

import java.util.List;

public final class DirectionCodecs {
    private static final List<Direction> BY_ID =
            List.of(Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);

    public Codec<Direction> rejectingUnknown() {
        return new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, BY_ID);
    }

    public Codec<Direction> wrapping() {
        return new ConstantCodec<>(new VarIntCodec(), OutOfBounds.WRAP, BY_ID);
    }

    public Codec<Direction> unsignedByteRemainder() {
        return new ConstantCodec<>(new UnsignedByteCodec(), OutOfBounds.REMAINDER, BY_ID);
    }
}
