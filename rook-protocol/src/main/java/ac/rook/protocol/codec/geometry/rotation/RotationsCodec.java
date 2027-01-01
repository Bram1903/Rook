/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.rotation;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.geometry.rotation.Rotations;

public final class RotationsCodec implements Codec<Rotations> {
    private static final int SIZE = 3 * Float.BYTES;

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= SIZE ? index + SIZE : -1;
    }

    @Override
    public Rotations decode(Buffer buffer, int index) {
        return new Rotations(
                Float.intBitsToFloat(buffer.intAt(index)),
                Float.intBitsToFloat(buffer.intAt(index + Float.BYTES)),
                Float.intBitsToFloat(buffer.intAt(index + 2 * Float.BYTES)));
    }

    @Override
    public int encode(Buffer buffer, int index, Rotations value) {
        buffer.putInt(index, Float.floatToRawIntBits(value.x()));
        buffer.putInt(index + Float.BYTES, Float.floatToRawIntBits(value.y()));
        buffer.putInt(index + 2 * Float.BYTES, Float.floatToRawIntBits(value.z()));
        return index + SIZE;
    }
}
