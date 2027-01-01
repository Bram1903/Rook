/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.vector;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.sent.CoordinateCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;

public final class LowPrecisionVectorCodec implements CoordinateCodec<Vector3d> {
    private static final int PACKED_SIZE = 6;
    private static final int SCALE_BITS = 3;
    private static final int CONTINUATION = 4;
    private static final int X_SHIFT = 3;
    private static final int Y_SHIFT = 18;
    private static final int Z_SHIFT = 33;
    private static final long AXIS_BITS = 32767L;
    private static final double MAX_STEPS = 32766.0;
    private static final double LARGEST = 1.7179869183E10;
    private static final double SMALLEST = 3.051944088384301E-5;

    private final NumberCodec varInt = new VarIntCodec();

    @Override
    public int skip(Buffer buffer, int index, int end) {
        if (index >= end) {
            return -1;
        }
        int lowest = buffer.byteAt(index) & 0xFF;
        if (lowest == 0) {
            return index + 1;
        }
        if (end - index < PACKED_SIZE) {
            return -1;
        }
        return (lowest & CONTINUATION) == 0 ? index + PACKED_SIZE : varInt.skip(buffer, index + PACKED_SIZE, end);
    }

    @Override
    public Vector3d decode(Buffer buffer, int index) {
        int lowest = buffer.byteAt(index) & 0xFF;
        if (lowest == 0) {
            return Vector3d.ZERO;
        }
        long packed = packed(buffer, index);
        long scale = scale(buffer, index);
        return Vector3d.of(
                unpack(packed >> X_SHIFT) * scale,
                unpack(packed >> Y_SHIFT) * scale,
                unpack(packed >> Z_SHIFT) * scale);
    }

    @Override
    public double coordinate(Buffer buffer, int index, Axis axis) {
        int lowest = buffer.byteAt(index) & 0xFF;
        if (lowest == 0) {
            return Vector3d.ZERO.get(axis);
        }
        return unpack(packed(buffer, index) >> axis.choose(X_SHIFT, Y_SHIFT, Z_SHIFT)) * scale(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, Vector3d value) {
        double x = sanitize(value.x());
        double y = sanitize(value.y());
        double z = sanitize(value.z());
        double largest = Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
        if (largest < SMALLEST) {
            buffer.putByte(index, 0);
            return index + 1;
        }
        long scale = (long) Math.ceil(largest);
        boolean partial = (scale & SCALE_BITS) != scale;
        long markers = partial ? (scale & SCALE_BITS) | CONTINUATION : scale;
        long packed = markers | pack(x / scale) << X_SHIFT | pack(y / scale) << Y_SHIFT | pack(z / scale) << Z_SHIFT;
        buffer.putByte(index, (int) packed);
        buffer.putByte(index + 1, (int) (packed >> 8));
        buffer.putInt(index + 2, (int) (packed >> 16));
        return partial ? varInt.encode(buffer, index + PACKED_SIZE, scale >> 2) : index + PACKED_SIZE;
    }

    private static long packed(Buffer buffer, int index) {
        int lowest = buffer.byteAt(index) & 0xFF;
        int middle = buffer.byteAt(index + 1) & 0xFF;
        long highest = buffer.intAt(index + 2) & 0xFFFFFFFFL;
        return highest << 16 | middle << 8 | lowest;
    }

    private long scale(Buffer buffer, int index) {
        int lowest = buffer.byteAt(index) & 0xFF;
        long scale = lowest & SCALE_BITS;
        if ((lowest & CONTINUATION) != 0) {
            scale |= (varInt.decode(buffer, index + PACKED_SIZE) & 0xFFFFFFFFL) << 2;
        }
        return scale;
    }

    private static double sanitize(double value) {
        return Double.isNaN(value) ? 0.0 : Math.clamp(value, -LARGEST, LARGEST);
    }

    private static long pack(double share) {
        return Math.round((share * 0.5 + 0.5) * MAX_STEPS);
    }

    private static double unpack(long bits) {
        return Math.min((int) (bits & AXIS_BITS), MAX_STEPS) * 2.0 / MAX_STEPS - 1.0;
    }
}
