/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.bytes;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;

public final class ByteWriter {

    private static final int INITIAL_BYTES = 64;
    private static final int MAX_REUSED_BYTES = 1 << 20;

    @Getter
    private byte[] array;

    @Getter
    private int length;

    public ByteWriter() {
        this(new byte[INITIAL_BYTES]);
    }

    public ByteWriter(byte[] array) {
        this.array = array;
    }

    public void clear() {
        length = 0;
        if (array.length > MAX_REUSED_BYTES) {
            array = new byte[INITIAL_BYTES];
        }
    }

    public byte[] moveTo(byte[] larger) {
        byte[] previous = array;
        System.arraycopy(previous, 0, larger, 0, length);
        array = larger;
        return previous;
    }

    public void shorten(int length) {
        this.length = length;
    }

    public byte[] toArray() {
        return Arrays.copyOf(array, length);
    }

    public int skip(int count) {
        if (count > array.length - length) {
            array = Arrays.copyOf(array, Math.max(Math.multiplyExact(array.length, 2), Math.addExact(length, count)));
        }
        int from = length;
        length += count;
        return from;
    }

    public void unsignedByte(int value) {
        int at = skip(1);
        array[at] = (byte) value;
    }

    public void bytes(byte[] from, int start, int count) {
        int at = skip(count);
        System.arraycopy(from, start, array, at, count);
    }

    public void bytes(byte[] from) {
        bytes(from, 0, from.length);
    }

    public void bytes(ByteWriter from) {
        bytes(from.array, 0, from.length);
    }

    public void varLong(long value) {
        int at = skip(varLongSize(value));
        long rest = value;
        while ((rest & ~0x7FL) != 0) {
            array[at++] = (byte) ((rest & 0x7F) | 0x80);
            rest >>>= 7;
        }
        array[at] = (byte) rest;
    }

    public void signed(long value) {
        varLong(zigzag(value));
    }

    public void fixedLong(long value) {
        int at = skip(Long.BYTES);
        for (int shift = Long.SIZE - Byte.SIZE; shift >= 0; shift -= Byte.SIZE) {
            array[at++] = (byte) (value >>> shift);
        }
    }

    public void decimal(double value) {
        fixedLong(Double.doubleToRawLongBits(value));
    }

    public void text(String text) {
        int size = Utf8.size(text);
        varLong(size);
        int at = skip(size);
        Utf8.write(text, array, at);
    }

    public void entries(Map<String, String> entries) {
        varLong(entries.size());
        for (Map.Entry<String, String> entry : entries.entrySet()) {
            text(entry.getKey());
            text(entry.getValue());
        }
    }

    public static int varLongSize(long value) {
        return Math.max(1, (Long.SIZE - Long.numberOfLeadingZeros(value) + 6) / 7);
    }

    public static int signedSize(long value) {
        return varLongSize(zigzag(value));
    }

    public static int textSize(String text) {
        int size = Utf8.size(text);
        return varLongSize(size) + size;
    }

    private static long zigzag(long value) {
        return (value << 1) ^ (value >> 63);
    }
}
