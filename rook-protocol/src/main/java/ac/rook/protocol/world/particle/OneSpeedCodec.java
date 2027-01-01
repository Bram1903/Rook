/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.geometry.vector.Vector3f;

// before 26.3 vanilla sends one speed for every axis
public final class OneSpeedCodec implements Codec<Vector3f> {

    @Override
    public int fixedSize() {
        return Float.BYTES;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= Float.BYTES ? index + Float.BYTES : -1;
    }

    @Override
    public Vector3f decode(Buffer buffer, int index) {
        float speed = Float.intBitsToFloat(buffer.intAt(index));
        return new Vector3f(speed, speed, speed);
    }

    @Override
    public int encode(Buffer buffer, int index, Vector3f value) {
        if (!value.equals(new Vector3f(value.x(), value.x(), value.x()))) {
            throw new IllegalArgumentException("Expected one speed for every axis before 26.3 but got " + value);
        }
        buffer.putInt(index, Float.floatToRawIntBits(value.x()));
        return index + Float.BYTES;
    }
}
