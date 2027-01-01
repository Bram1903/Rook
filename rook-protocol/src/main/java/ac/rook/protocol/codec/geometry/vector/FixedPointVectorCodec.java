/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.vector;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.sent.CoordinateCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;

import java.math.RoundingMode;

public final class FixedPointVectorCodec implements CoordinateCodec<Vector3d> {
    private final NumberCodec coordinate;
    private final double stepsPerBlock;
    private final RoundingMode rounding;

    public FixedPointVectorCodec(NumberCodec coordinate, double stepsPerBlock, RoundingMode rounding) {
        if (rounding != RoundingMode.FLOOR && rounding != RoundingMode.DOWN) {
            throw new IllegalArgumentException("Expected rounding down or toward zero but got " + rounding);
        }
        this.coordinate = coordinate;
        this.stepsPerBlock = stepsPerBlock;
        this.rounding = rounding;
    }

    @Override
    public int fixedSize() {
        int axis = coordinate.fixedSize();
        return axis == NO_FIXED_SIZE ? NO_FIXED_SIZE : 3 * axis;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = index;
        for (int axis = 0; axis < 3 && at >= 0; axis++) {
            at = coordinate.skip(buffer, at, end);
        }
        return at;
    }

    @Override
    public Vector3d decode(Buffer buffer, int index) {
        int y = coordinate.skip(buffer, index, buffer.length());
        int z = coordinate.skip(buffer, y, buffer.length());
        return Vector3d.of(
                coordinate.decode(buffer, index) / stepsPerBlock,
                coordinate.decode(buffer, y) / stepsPerBlock,
                coordinate.decode(buffer, z) / stepsPerBlock);
    }

    @Override
    public double coordinate(Buffer buffer, int index, Axis axis) {
        int y = coordinate.skip(buffer, index, buffer.length());
        int z = coordinate.skip(buffer, y, buffer.length());
        return coordinate.decode(buffer, axis.choose(index, y, z)) / stepsPerBlock;
    }

    @Override
    public int encode(Buffer buffer, int index, Vector3d value) {
        int at = coordinate.encode(buffer, index, steps(value.x()));
        at = coordinate.encode(buffer, at, steps(value.y()));
        return coordinate.encode(buffer, at, steps(value.z()));
    }

    private long steps(double blocks) {
        double steps = blocks * stepsPerBlock;
        return (long) (rounding == RoundingMode.FLOOR ? Math.floor(steps) : steps);
    }
}
