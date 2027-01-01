/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.vector;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.geometry.vector.Vector3i;

public final class Vector3iCodec implements Codec<Vector3i> {
    private final NumberCodec coordinate;

    public Vector3iCodec(NumberCodec coordinate) {
        this.coordinate = coordinate;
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
    public Vector3i decode(Buffer buffer, int index) {
        int y = coordinate.skip(buffer, index, buffer.length());
        int z = coordinate.skip(buffer, y, buffer.length());
        return new Vector3i((int) coordinate.decode(buffer, index), (int) coordinate.decode(buffer, y), (int)
                coordinate.decode(buffer, z));
    }

    @Override
    public int encode(Buffer buffer, int index, Vector3i value) {
        int at = coordinate.encode(buffer, index, value.x());
        at = coordinate.encode(buffer, at, value.y());
        return coordinate.encode(buffer, at, value.z());
    }
}
