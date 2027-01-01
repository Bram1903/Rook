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

public final class Vector3dCodec implements CoordinateCodec<Vector3d> {
    private static final int SIZE = 3 * Double.BYTES;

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
                Double.longBitsToDouble(buffer.longAt(index)),
                Double.longBitsToDouble(buffer.longAt(index + Double.BYTES)),
                Double.longBitsToDouble(buffer.longAt(index + 2 * Double.BYTES)));
    }

    @Override
    public double coordinate(Buffer buffer, int index, Axis axis) {
        return Double.longBitsToDouble(
                buffer.longAt(axis.choose(index, index + Double.BYTES, index + 2 * Double.BYTES)));
    }

    @Override
    public int encode(Buffer buffer, int index, Vector3d value) {
        buffer.putLong(index, Double.doubleToRawLongBits(value.x()));
        buffer.putLong(index + Double.BYTES, Double.doubleToRawLongBits(value.y()));
        buffer.putLong(index + 2 * Double.BYTES, Double.doubleToRawLongBits(value.z()));
        return index + SIZE;
    }
}
