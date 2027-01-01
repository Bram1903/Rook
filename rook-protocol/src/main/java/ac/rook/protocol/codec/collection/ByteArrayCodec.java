/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.collection;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

public final class ByteArrayCodec implements Codec<byte[]> {
    private static final NumberCodec LENGTH = new VarIntCodec();

    private final int maxLength;

    public ByteArrayCodec(int maxLength) {
        this.maxLength = maxLength;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int start = LENGTH.skip(buffer, index, end);
        if (start < 0) {
            return -1;
        }
        long length = LENGTH.decode(buffer, index);
        return length < 0 || length > maxLength || length > end - start ? -1 : start + (int) length;
    }

    @Override
    public byte[] decode(Buffer buffer, int index) {
        int start = LENGTH.skip(buffer, index, buffer.length());
        return new ByteSpan(buffer, start, start + (int) LENGTH.decode(buffer, index)).copy();
    }

    @Override
    public int encode(Buffer buffer, int index, byte[] value) {
        if (value.length > maxLength) {
            throw new IllegalArgumentException(
                    "Expected an array of at most " + maxLength + " bytes but got " + value.length);
        }
        int at = LENGTH.encode(buffer, index, value.length);
        for (byte next : value) {
            buffer.putByte(at++, next);
        }
        return at;
    }
}
