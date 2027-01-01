/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.util.List;

public final class DifficultyCodecs {
    private static final List<Difficulty> DIFFICULTIES =
            List.of(Difficulty.PEACEFUL, Difficulty.EASY, Difficulty.NORMAL, Difficulty.HARD);

    public Codec<Difficulty> unsignedByte() {
        return new ConstantCodec<>(new UnsignedByteCodec(), OutOfBounds.REMAINDER, DIFFICULTIES);
    }

    public Codec<Difficulty> varInt() {
        return new ConstantCodec<>(new VarIntCodec(), OutOfBounds.WRAP, DIFFICULTIES);
    }
}
