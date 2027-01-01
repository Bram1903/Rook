/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.sent;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.geometry.direction.Axis;

public interface NullableCoordinateCodec<T> extends NullableCodec<T> {

    boolean readsCoordinates();

    boolean present(Buffer buffer, int index);

    double coordinate(Buffer buffer, int index, Axis axis);
}
