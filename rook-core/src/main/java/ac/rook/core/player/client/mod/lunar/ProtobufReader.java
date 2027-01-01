/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lunar;

import java.nio.charset.StandardCharsets;

// one field at a time. One that is not taken is passed over, and one of another type reads as empty or 0
final class ProtobufReader {
    private static final int VARINT = 0;
    private static final int FIXED_64 = 1;
    private static final int DELIMITED = 2;
    private static final int FIXED_32 = 5;
    private static final int MAX_VARINT_BITS = 70;

    private final byte[] bytes;
    private final int end;
    private int at;
    private int field;
    private long number;
    private int valueStart;
    private int valueEnd;

    ProtobufReader(byte[] bytes) {
        this(bytes, 0, bytes.length);
    }

    private ProtobufReader(byte[] bytes, int start, int end) {
        this.bytes = bytes;
        this.at = start;
        this.end = end;
    }

    // throws IllegalArgumentException for bytes that are no message
    boolean next() {
        if (at == end) {
            return false;
        }
        long key = varint();
        field = (int) (key >>> 3);
        int type = (int) (key & 7);
        number = type == VARINT ? varint() : 0;
        long length = switch (type) {
            case VARINT -> 0;
            case FIXED_64 -> Long.BYTES;
            case FIXED_32 -> Integer.BYTES;
            case DELIMITED -> varint();
            default -> throw new IllegalArgumentException("Unknown type " + type + " of field " + field);
        };
        if (length < 0 || length > end - at) {
            throw new IllegalArgumentException("Field " + field + " is longer than its message");
        }
        valueStart = at;
        at += (int) length;
        valueEnd = type == DELIMITED ? at : valueStart;
        return true;
    }

    int field() {
        return field;
    }

    long number() {
        return number;
    }

    String text() {
        return new String(bytes, valueStart, valueEnd - valueStart, StandardCharsets.UTF_8);
    }

    ProtobufReader message() {
        return new ProtobufReader(bytes, valueStart, valueEnd);
    }

    private long varint() {
        long value = 0;
        for (int shift = 0; shift < MAX_VARINT_BITS && at < end; shift += Byte.SIZE - 1) {
            byte next = bytes[at++];
            value |= (long) (next & 0x7f) << shift;
            if (next >= 0) {
                return value;
            }
        }
        throw new IllegalArgumentException("A number does not end");
    }
}
