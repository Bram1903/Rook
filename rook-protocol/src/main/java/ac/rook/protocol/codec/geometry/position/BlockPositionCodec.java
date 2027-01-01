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
import ac.rook.protocol.geometry.position.BlockPosition;

public final class BlockPositionCodec implements CoordinateCodec<BlockPosition> {
    private static final int HORIZONTAL_BITS = 26;
    private static final int VERTICAL_BITS = 12;

    public BlockPositionCodec() {}

    @Override
    public int fixedSize() {
        return Long.BYTES;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= Long.BYTES ? index + Long.BYTES : -1;
    }

    @Override
    public BlockPosition decode(Buffer buffer, int index) {
        long packed = buffer.longAt(index);
        return new BlockPosition(
                part(packed, 38, HORIZONTAL_BITS), part(packed, 0, VERTICAL_BITS), part(packed, 12, HORIZONTAL_BITS));
    }

    @Override
    public double coordinate(Buffer buffer, int index, Axis axis) {
        return part(
                buffer.longAt(index),
                axis.choose(38, 0, 12),
                axis.choose(HORIZONTAL_BITS, VERTICAL_BITS, HORIZONTAL_BITS));
    }

    @Override
    public int encode(Buffer buffer, int index, BlockPosition value) {
        long packed = (value.x() & mask(HORIZONTAL_BITS)) << 38
                | (value.y() & mask(VERTICAL_BITS)) << 0
                | (value.z() & mask(HORIZONTAL_BITS)) << 12;
        buffer.putLong(index, packed);
        return index + Long.BYTES;
    }

    // the part is shifted to the top of the long first, so the shift back down restores its sign
    private static int part(long packed, int shift, int bits) {
        return (int) (packed << (Long.SIZE - shift - bits) >> (Long.SIZE - bits));
    }

    private static long mask(int bits) {
        return (1L << bits) - 1;
    }
}
