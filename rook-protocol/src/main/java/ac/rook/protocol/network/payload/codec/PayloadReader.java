/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.payload.codec;

import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.network.payload.MalformedPayloadException;

public final class PayloadReader {
    private static final NumberCodec BOOLEAN = new BooleanCodec();
    private static final NumberCodec INT = new IntCodec();
    private static final NumberCodec VAR_INT = new VarIntCodec();

    private final ByteSpan bytes;
    private int at;

    public PayloadReader(ByteSpan bytes) {
        this.bytes = bytes;
        this.at = bytes.start();
    }

    public int remaining() {
        return bytes.end() - at;
    }

    public boolean readBoolean() {
        return read(BOOLEAN) != 0;
    }

    public int readInt() {
        return (int) read(INT);
    }

    public int readVarInt() {
        return (int) read(VAR_INT);
    }

    public String readString(int maxLength) {
        if (maxLength < 0 || maxLength > StringCodec.MAX_CHARACTERS) {
            throw new IllegalArgumentException(
                    "Expected a string length of 0 to " + StringCodec.MAX_CHARACTERS + " but got " + maxLength);
        }
        return read(new StringCodec(maxLength));
    }

    public byte[] readRemaining(int maxLength) {
        if (remaining() > maxLength) {
            throw new MalformedPayloadException(
                    "Expected at most " + maxLength + " bytes left of the payload but got " + remaining());
        }
        byte[] rest = new ByteSpan(bytes.buffer(), at, bytes.end()).copy();
        at = bytes.end();
        return rest;
    }

    private long read(NumberCodec codec) {
        int next = next(codec.skip(bytes.buffer(), at, bytes.end()));
        long value = codec.decode(bytes.buffer(), at);
        at = next;
        return value;
    }

    private <T> T read(Codec<T> codec) {
        int next = next(codec.skip(bytes.buffer(), at, bytes.end()));
        T value = codec.decode(bytes.buffer(), at);
        at = next;
        return value;
    }

    private int next(int skipped) {
        if (skipped < 0) {
            throw new MalformedPayloadException("Cannot read the value at byte " + at + " of the payload");
        }
        return skipped;
    }
}
