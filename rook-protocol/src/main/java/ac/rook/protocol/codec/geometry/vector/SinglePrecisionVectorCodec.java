/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.vector;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.sent.CoordinateCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;

public final class SinglePrecisionVectorCodec implements CoordinateCodec<Vector3d> {
    private static final int SIZE = 3 * Float.BYTES;

    @Override
    public int fixedSize() {
        return SIZE;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= SIZE ? index + SIZE : -1;
    }

    @Override
    public Vector3d decode(Buffer buffer, int index) {
        return Vector3d.of(
                Float.intBitsToFloat(buffer.intAt(index)),
                Float.intBitsToFloat(buffer.intAt(index + Float.BYTES)),
                Float.intBitsToFloat(buffer.intAt(index + 2 * Float.BYTES)));
    }

    @Override
    public double coordinate(Buffer buffer, int index, Axis axis) {
        return Float.intBitsToFloat(buffer.intAt(axis.choose(index, index + Float.BYTES, index + 2 * Float.BYTES)));
    }

    @Override
    public int encode(Buffer buffer, int index, Vector3d value) {
        buffer.putInt(index, Float.floatToRawIntBits((float) value.x()));
        buffer.putInt(index + Float.BYTES, Float.floatToRawIntBits((float) value.y()));
        buffer.putInt(index + 2 * Float.BYTES, Float.floatToRawIntBits((float) value.z()));
        return index + SIZE;
    }
}
