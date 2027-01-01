/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.floating.DoubleCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.codec.number.signed.LongCodec;
import ac.rook.protocol.codec.number.signed.ShortCodec;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;
import ac.rook.protocol.codec.number.unsigned.UnsignedShortCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.number.variable.VarLongCodec;

// a switch over a closed set calls each codec's own class, where the JIT inlines no call through an interface with many
public enum NumberKind {
    BOOLEAN,
    BYTE,
    UNSIGNED_BYTE,
    SHORT,
    UNSIGNED_SHORT,
    INT,
    LONG,
    FLOAT,
    DOUBLE,
    VAR_INT,
    VAR_LONG;

    private static final BooleanCodec BOOLEAN_CODEC = new BooleanCodec();
    private static final ByteCodec BYTE_CODEC = new ByteCodec();
    private static final UnsignedByteCodec UNSIGNED_BYTE_CODEC = new UnsignedByteCodec();
    private static final ShortCodec SHORT_CODEC = new ShortCodec();
    private static final UnsignedShortCodec UNSIGNED_SHORT_CODEC = new UnsignedShortCodec();
    private static final IntCodec INT_CODEC = new IntCodec();
    private static final LongCodec LONG_CODEC = new LongCodec();
    private static final FloatCodec FLOAT_CODEC = new FloatCodec();
    private static final DoubleCodec DOUBLE_CODEC = new DoubleCodec();
    private static final VarIntCodec VAR_INT_CODEC = new VarIntCodec();
    private static final VarLongCodec VAR_LONG_CODEC = new VarLongCodec();

    public long decode(Buffer buffer, int index) {
        return switch (this) {
            case BOOLEAN -> BOOLEAN_CODEC.decode(buffer, index);
            case BYTE -> BYTE_CODEC.decode(buffer, index);
            case UNSIGNED_BYTE -> UNSIGNED_BYTE_CODEC.decode(buffer, index);
            case SHORT -> SHORT_CODEC.decode(buffer, index);
            case UNSIGNED_SHORT -> UNSIGNED_SHORT_CODEC.decode(buffer, index);
            case INT -> INT_CODEC.decode(buffer, index);
            case LONG -> LONG_CODEC.decode(buffer, index);
            case FLOAT -> FLOAT_CODEC.decode(buffer, index);
            case DOUBLE -> DOUBLE_CODEC.decode(buffer, index);
            case VAR_INT -> VAR_INT_CODEC.decode(buffer, index);
            case VAR_LONG -> VAR_LONG_CODEC.decode(buffer, index);
        };
    }

    public int skip(Buffer buffer, int index, int end) {
        return switch (this) {
            case BOOLEAN -> BOOLEAN_CODEC.skip(buffer, index, end);
            case BYTE -> BYTE_CODEC.skip(buffer, index, end);
            case UNSIGNED_BYTE -> UNSIGNED_BYTE_CODEC.skip(buffer, index, end);
            case SHORT -> SHORT_CODEC.skip(buffer, index, end);
            case UNSIGNED_SHORT -> UNSIGNED_SHORT_CODEC.skip(buffer, index, end);
            case INT -> INT_CODEC.skip(buffer, index, end);
            case LONG -> LONG_CODEC.skip(buffer, index, end);
            case FLOAT -> FLOAT_CODEC.skip(buffer, index, end);
            case DOUBLE -> DOUBLE_CODEC.skip(buffer, index, end);
            case VAR_INT -> VAR_INT_CODEC.skip(buffer, index, end);
            case VAR_LONG -> VAR_LONG_CODEC.skip(buffer, index, end);
        };
    }
}
