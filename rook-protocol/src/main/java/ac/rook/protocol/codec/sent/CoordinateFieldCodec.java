/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.sent;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.geometry.direction.Axis;

public interface CoordinateFieldCodec extends FieldCodec {

    boolean readsCoordinates(int field);

    boolean present(int field, Buffer buffer, int index);

    double coordinate(int field, Buffer buffer, int index, Axis axis);
}
