/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.payload.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.StringCodec;

public final class PayloadWriter {
    private static final NumberCodec BOOLEAN = new BooleanCodec();
    private static final NumberCodec BYTE = new ByteCodec();
    private static final NumberCodec INT = new IntCodec();
    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final Codec<String> STRING = new StringCodec();

    private final Buffer buffer = new Buffer();
    private int at;

    public byte[] bytes() {
        return buffer.copy(0, buffer.length());
    }

    public void writeBoolean(boolean value) {
        at = BOOLEAN.encode(buffer, at, value ? 1 : 0);
    }

    public void writeByte(int value) {
        at = BYTE.encode(buffer, at, value);
    }

    public void writeInt(int value) {
        at = INT.encode(buffer, at, value);
    }

    public void writeVarInt(int value) {
        at = VAR_INT.encode(buffer, at, value);
    }

    public void writeString(String value) {
        at = STRING.encode(buffer, at, value);
    }

    public void writeBytes(byte[] value) {
        for (byte next : value) {
            buffer.putByte(at++, next);
        }
    }
}
