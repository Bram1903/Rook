/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.position;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.sent.CoordinateCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.SectionPosition;

public final class SectionPositionCodec implements CoordinateCodec<SectionPosition> {
    private static final int HORIZONTAL_BITS = 22;
    private static final int VERTICAL_BITS = 20;
    private static final int X_SHIFT = 42;
    private static final int Z_SHIFT = 20;

    @Override
    public int fixedSize() {
        return Long.BYTES;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= Long.BYTES ? index + Long.BYTES : -1;
    }

    @Override
    public SectionPosition decode(Buffer buffer, int index) {
        long packed = buffer.longAt(index);
        return new SectionPosition(x(packed), y(packed), z(packed));
    }

    @Override
    public double coordinate(Buffer buffer, int index, Axis axis) {
        long packed = buffer.longAt(index);
        return axis.choose(x(packed), y(packed), z(packed));
    }

    @Override
    public int encode(Buffer buffer, int index, SectionPosition value) {
        long packed = (value.x() & ((1L << HORIZONTAL_BITS) - 1)) << X_SHIFT
                | (value.z() & ((1L << HORIZONTAL_BITS) - 1)) << Z_SHIFT
                | (value.y() & ((1L << VERTICAL_BITS) - 1));
        buffer.putLong(index, packed);
        return index + Long.BYTES;
    }

    private static int x(long packed) {
        return (int) (packed >> X_SHIFT);
    }

    private static int y(long packed) {
        return (int) (packed << (Long.SIZE - VERTICAL_BITS) >> (Long.SIZE - VERTICAL_BITS));
    }

    private static int z(long packed) {
        return (int) (packed << (Long.SIZE - Z_SHIFT - HORIZONTAL_BITS) >> (Long.SIZE - HORIZONTAL_BITS));
    }
}
