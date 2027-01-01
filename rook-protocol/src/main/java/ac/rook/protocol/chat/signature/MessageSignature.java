/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.signature;

import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Objects;

public final class MessageSignature {
    private final byte[] bytes;

    private MessageSignature(byte[] bytes) {
        this.bytes = bytes.clone();
    }

    public static MessageSignature of(byte[] bytes) {
        return new MessageSignature(bytes);
    }

    public byte[] bytes() {
        return bytes.clone();
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof MessageSignature signature && Arrays.equals(signature.bytes, bytes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(bytes);
    }

    @Override
    public String toString() {
        return "MessageSignature[" + bytes.length + " bytes]";
    }

    public record Packed(int id, @Nullable MessageSignature signature) {
        public static Packed of(int id) {
            if (id < 0) {
                throw new IllegalArgumentException("Expected a signature id of 0 or more but got " + id);
            }
            return new Packed(id, null);
        }

        public static Packed of(MessageSignature signature) {
            return new Packed(-1, Objects.requireNonNull(signature));
        }

        @Override
        public String toString() {
            return signature == null ? "Packed[" + id + "]" : "Packed[" + signature + "]";
        }
    }
}
