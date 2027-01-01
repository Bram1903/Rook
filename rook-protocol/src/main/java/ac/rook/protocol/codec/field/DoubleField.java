/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field;

import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.NumberFieldCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.DoubleCodec;

import java.util.Objects;

public record DoubleField(int index) implements Field {
    private static final NumberCodec DOUBLE = new DoubleCodec();

    public DoubleField {
        Objects.checkIndex(index, MAX_FIELDS);
    }

    public FieldCodec asDouble() {
        return new NumberFieldCodec(index, DOUBLE);
    }
}
