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

public abstract sealed class ShortVectorCodec implements CoordinateCodec<Vector3d>
        permits DeltaCodec, ShortMotionCodec {
    private static final int SIZE = 3 * Short.BYTES;

    abstract double stepsPerBlock();

    abstract int steps(double blocks);

    @Override
    public final int fixedSize() {
        return SIZE;
    }

    @Override
    public final int skip(Buffer buffer, int index, int end) {
        return end - index >= SIZE ? index + SIZE : -1;
    }

    @Override
    public final Vector3d decode(Buffer buffer, int index) {
        return Vector3d.of(
                coordinate(buffer, index, Axis.X),
                coordinate(buffer, index, Axis.Y),
                coordinate(buffer, index, Axis.Z));
    }

    @Override
    public final double coordinate(Buffer buffer, int index, Axis axis) {
        return buffer.shortAt(axis.choose(index, index + Short.BYTES, index + 2 * Short.BYTES)) / stepsPerBlock();
    }

    @Override
    public final int encode(Buffer buffer, int index, Vector3d value) {
        buffer.putShort(index, steps(value.x()));
        buffer.putShort(index + Short.BYTES, steps(value.y()));
        buffer.putShort(index + 2 * Short.BYTES, steps(value.z()));
        return index + SIZE;
    }
}
