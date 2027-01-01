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
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.codec.number.signed.ShortCodec;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;
import ac.rook.protocol.codec.number.unsigned.UnsignedShortCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.util.Objects;

public record IntField(int index) implements Field {
    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final NumberCodec INT = new IntCodec();
    private static final NumberCodec SHORT = new ShortCodec();
    private static final NumberCodec BYTE = new ByteCodec();
    private static final NumberCodec UNSIGNED_BYTE = new UnsignedByteCodec();
    private static final NumberCodec UNSIGNED_SHORT = new UnsignedShortCodec();

    public IntField {
        Objects.checkIndex(index, MAX_FIELDS);
    }

    public FieldCodec as(NumberCodec codec) {
        return new NumberFieldCodec(index, codec);
    }

    public FieldCodec asVarInt() {
        return new NumberFieldCodec(index, VAR_INT);
    }

    public FieldCodec asInt() {
        return new NumberFieldCodec(index, INT);
    }

    public FieldCodec asShort() {
        return new NumberFieldCodec(index, SHORT);
    }

    public FieldCodec asByte() {
        return new NumberFieldCodec(index, BYTE);
    }

    public FieldCodec asUnsignedByte() {
        return new NumberFieldCodec(index, UNSIGNED_BYTE);
    }

    public FieldCodec asUnsignedShort() {
        return new NumberFieldCodec(index, UNSIGNED_SHORT);
    }
}
