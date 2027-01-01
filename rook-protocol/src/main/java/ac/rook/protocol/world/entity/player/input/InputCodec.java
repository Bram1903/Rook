/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.player.input;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;

public final class InputCodec implements Codec<Input> {
    private static final NumberCodec KEYS = new UnsignedByteCodec();

    private final InputKeys inputs;

    public InputCodec(InputKeys inputs) {
        this.inputs = inputs;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return KEYS.skip(buffer, index, end);
    }

    @Override
    public Input decode(Buffer buffer, int index) {
        return inputs.input(KEYS.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, Input value) {
        return KEYS.encode(buffer, index, inputs.keys(value));
    }
}
