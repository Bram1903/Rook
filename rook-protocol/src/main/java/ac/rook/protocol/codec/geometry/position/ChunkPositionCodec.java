/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.position;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.sent.CoordinateCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.ChunkPosition;

public final class ChunkPositionCodec implements CoordinateCodec<ChunkPosition> {
    private final NumberCodec coordinate;
    private final boolean xFirst;

    public ChunkPositionCodec(NumberCodec coordinate, boolean xFirst) {
        this.coordinate = coordinate;
        this.xFirst = xFirst;
    }

    @Override
    public int fixedSize() {
        int axis = coordinate.fixedSize();
        return axis == NO_FIXED_SIZE ? NO_FIXED_SIZE : 2 * axis;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int second = coordinate.skip(buffer, index, end);
        return second < 0 ? -1 : coordinate.skip(buffer, second, end);
    }

    @Override
    public ChunkPosition decode(Buffer buffer, int index) {
        int first = (int) coordinate.decode(buffer, index);
        int second = (int) coordinate.decode(buffer, coordinate.skip(buffer, index, buffer.length()));
        return xFirst ? new ChunkPosition(first, second) : new ChunkPosition(second, first);
    }

    @Override
    public double coordinate(Buffer buffer, int index, Axis axis) {
        if (axis == Axis.Y) {
            throw new IllegalArgumentException("No Y in a chunk position");
        }
        boolean first = (axis == Axis.X) == xFirst;
        return (int) coordinate.decode(buffer, first ? index : coordinate.skip(buffer, index, buffer.length()));
    }

    @Override
    public int encode(Buffer buffer, int index, ChunkPosition value) {
        int at = coordinate.encode(buffer, index, xFirst ? value.x() : value.z());
        return coordinate.encode(buffer, at, xFirst ? value.z() : value.x());
    }
}
