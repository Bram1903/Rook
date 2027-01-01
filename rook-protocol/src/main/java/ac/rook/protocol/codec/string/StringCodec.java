/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.string;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.nio.charset.StandardCharsets;

public final class StringCodec implements Codec<String> {
    public static final int MAX_CHARACTERS = Short.MAX_VALUE;
    public static final int MAX_TEXT_CHARACTERS = 262_144;
    // a char takes three bytes at most
    private static final int MAX_BYTES_PER_CHARACTER = 3;
    private static final NumberCodec LENGTH = new VarIntCodec();

    private final int maxLength;

    public StringCodec(int maxLength) {
        if (maxLength < 0 || maxLength > MAX_TEXT_CHARACTERS) {
            throw new IllegalArgumentException(
                    "Expected a string length of 0 to " + MAX_TEXT_CHARACTERS + " but got " + maxLength);
        }
        this.maxLength = maxLength;
    }

    public StringCodec() {
        this(MAX_CHARACTERS);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int start = LENGTH.skip(buffer, index, end);
        if (start < 0) {
            return -1;
        }
        long length = LENGTH.decode(buffer, index);
        if (length < 0 || length > (long) maxLength * MAX_BYTES_PER_CHARACTER || length > end - start) {
            return -1;
        }
        int stop = start + (int) length;
        if (length > maxLength && text(buffer, start, stop).length() > maxLength) {
            return -1;
        }
        return stop;
    }

    @Override
    public String decode(Buffer buffer, int index) {
        int start = LENGTH.skip(buffer, index, buffer.length());
        return text(buffer, start, start + (int) LENGTH.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, String value) {
        if (value.length() > maxLength) {
            throw new IllegalArgumentException(
                    "Expected a string of at most " + maxLength + " characters but got " + value.length());
        }
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        int at = LENGTH.encode(buffer, index, bytes.length);
        for (byte next : bytes) {
            buffer.putByte(at++, next);
        }
        return at;
    }

    private static String text(Buffer buffer, int start, int stop) {
        byte[] bytes = new byte[stop - start];
        buffer.bytesAt(start, bytes, 0, bytes.length);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
