/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.rotation;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.geometry.direction.Rotation;

public final class RotationCodec implements Codec<Rotation> {
    private static final int SIZE = 2 * Float.BYTES;

    @Override
    public int fixedSize() {
        return SIZE;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= SIZE ? index + SIZE : -1;
    }

    @Override
    public Rotation decode(Buffer buffer, int index) {
        return new Rotation(
                Float.intBitsToFloat(buffer.intAt(index)), Float.intBitsToFloat(buffer.intAt(index + Float.BYTES)));
    }

    @Override
    public int encode(Buffer buffer, int index, Rotation value) {
        buffer.putInt(index, Float.floatToRawIntBits(value.yaw()));
        buffer.putInt(index + Float.BYTES, Float.floatToRawIntBits(value.pitch()));
        return index + SIZE;
    }
}
