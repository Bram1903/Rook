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
import ac.rook.protocol.codec.number.signed.LongCodec;
import ac.rook.protocol.codec.number.variable.VarLongCodec;

import java.util.Objects;

public record LongField(int index) implements Field {
    private static final NumberCodec LONG = new LongCodec();
    private static final NumberCodec VAR_LONG = new VarLongCodec();

    public LongField {
        Objects.checkIndex(index, MAX_FIELDS);
    }

    public FieldCodec asLong() {
        return new NumberFieldCodec(index, LONG);
    }

    public FieldCodec asVarLong() {
        return new NumberFieldCodec(index, VAR_LONG);
    }
}
