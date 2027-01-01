/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number.variable;

import ac.rook.protocol.codec.Buffer;

final class VariableLengthNumber {
    private static final int CONTINUATION = 0x80;
    private static final int VALUE_BITS = 0x7F;

    private final int maxBytes;

    VariableLengthNumber(int maxBytes) {
        this.maxBytes = maxBytes;
    }

    int skip(Buffer buffer, int index, int end) {
        for (int read = 0; read < maxBytes; read++) {
            int at = index + read;
            if (at >= end) {
                return -1;
            }
            if ((buffer.byteAt(at) & CONTINUATION) == 0) {
                return at + 1;
            }
        }
        return -1;
    }

    long decode(Buffer buffer, int index) {
        long value = 0;
        int read = 0;
        byte next;
        do {
            next = buffer.byteAt(index + read);
            value |= (long) (next & VALUE_BITS) << (read * 7);
            read++;
        } while ((next & CONTINUATION) != 0);
        return value;
    }

    int encode(Buffer buffer, int index, long value) {
        long remaining = value;
        int at = index;
        while ((remaining & ~VALUE_BITS) != 0) {
            buffer.putByte(at++, (int) (remaining & VALUE_BITS) | CONTINUATION);
            remaining >>>= 7;
        }
        buffer.putByte(at++, (int) remaining);
        return at;
    }
}
