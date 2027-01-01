/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.bytes;

import lombok.Getter;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.SequencedMap;

// a length comes from the file, so none may reach past the last byte
public final class ByteReader {

    @Getter
    private final byte[] array;

    private final int limit;

    @Getter
    private int position;

    public ByteReader(byte[] array) {
        this(array, 0, array.length);
    }

    public ByteReader(byte[] array, int from, int length) {
        this.array = array;
        this.limit = from + length;
        this.position = from;
    }

    public int left() {
        return limit - position;
    }

    public int skip(long count) {
        if (count < 0 || count > left()) {
            throw new IllegalStateException(count + " bytes, but only " + left() + " are left");
        }
        int from = position;
        position += (int) count;
        return from;
    }

    public ByteReader part(long count) {
        return new ByteReader(array, skip(count), (int) count);
    }

    public byte[] bytes(long count) {
        int from = skip(count);
        byte[] copy = new byte[(int) count];
        System.arraycopy(array, from, copy, 0, copy.length);
        return copy;
    }

    public int unsignedByte() {
        return array[skip(1)] & 0xFF;
    }

    public long varLong() {
        long value = 0;
        for (int shift = 0; shift < Long.SIZE; shift += 7) {
            int next = unsignedByte();
            value |= (long) (next & 0x7F) << shift;
            if ((next & 0x80) == 0) {
                return value;
            }
        }
        throw new IllegalStateException("A number longer than ten bytes");
    }

    public int count(int max, String what) {
        long count = varLong();
        if (count < 0 || count > max) {
            throw new IllegalStateException(count + " " + what + ", more than " + max);
        }
        return (int) count;
    }

    public long signed() {
        long value = varLong();
        return (value >>> 1) ^ -(value & 1);
    }

    public long fixedLong() {
        int from = skip(Long.BYTES);
        long value = 0;
        for (int index = 0; index < Long.BYTES; index++) {
            value = value << Byte.SIZE | array[from + index] & 0xFF;
        }
        return value;
    }

    public double decimal() {
        return Double.longBitsToDouble(fixedLong());
    }

    public String text() {
        int length = count(left(), "bytes of text");
        return new String(array, skip(length), length, StandardCharsets.UTF_8);
    }

    public SequencedMap<String, String> entries() {
        int count = count(left(), "entries");
        SequencedMap<String, String> entries = new LinkedHashMap<>();
        for (int index = 0; index < count; index++) {
            entries.put(text(), text());
        }
        return entries;
    }
}
