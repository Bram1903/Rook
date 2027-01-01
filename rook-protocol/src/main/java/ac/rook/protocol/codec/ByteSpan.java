/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec;

public record ByteSpan(Buffer buffer, int start, int end) {

    public ByteSpan(byte[] bytes) {
        this(Buffer.wrap(bytes.clone()), 0, bytes.length);
    }

    public int length() {
        return end - start;
    }

    public byte[] copy() {
        byte[] bytes = new byte[length()];
        buffer.bytesAt(start, bytes, 0, bytes.length);
        return bytes;
    }

    public int copyTo(Buffer out, int index) {
        out.putBytes(index, buffer, start, length());
        return index + length();
    }
}
