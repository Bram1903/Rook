/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.signature;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ByteArrayCodec;

public final class MessageSignatureCodec implements Codec<MessageSignature> {
    private static final int BYTES = 256;
    private static final Codec<byte[]> SIZED = new ByteArrayCodec(Integer.MAX_VALUE);

    private final boolean fixed;

    private MessageSignatureCodec(boolean fixed) {
        this.fixed = fixed;
    }

    public static MessageSignatureCodec sized() {
        return new MessageSignatureCodec(false);
    }

    public static MessageSignatureCodec fixed() {
        return new MessageSignatureCodec(true);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        if (!fixed) {
            return SIZED.skip(buffer, index, end);
        }
        return end - index >= BYTES ? index + BYTES : -1;
    }

    @Override
    public MessageSignature decode(Buffer buffer, int index) {
        return MessageSignature.of(
                fixed ? new ByteSpan(buffer, index, index + BYTES).copy() : SIZED.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, MessageSignature value) {
        byte[] bytes = value.bytes();
        if (!fixed) {
            return SIZED.encode(buffer, index, bytes);
        }
        if (bytes.length != BYTES) {
            throw new IllegalArgumentException("Expected a signature of " + BYTES + " bytes but got " + bytes.length);
        }
        for (int at = 0; at < BYTES; at++) {
            buffer.putByte(index + at, bytes[at]);
        }
        return index + BYTES;
    }
}
