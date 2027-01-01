/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec;

import io.netty.buffer.ByteBuf;
import org.jspecify.annotations.Nullable;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.Objects;

public final class Buffer {
    private static final VarHandle SHORT = MethodHandles.byteArrayViewVarHandle(short[].class, ByteOrder.BIG_ENDIAN);
    private static final VarHandle INT = MethodHandles.byteArrayViewVarHandle(int[].class, ByteOrder.BIG_ENDIAN);
    private static final VarHandle LONG = MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.BIG_ENDIAN);
    private static final byte[] NOTHING = new byte[0];
    private static final int FIRST_CAPACITY = 16; // most packets Rook sends are pings, of at most 6 bytes
    // above this one call copies faster than the longs do
    private static final int LONGS_AT_MOST = 512;

    private byte[] array;
    private @Nullable ByteBuf packet;
    private int start;
    private int length;
    private @Nullable NestedStackEnds nestedStackEnds;
    private @Nullable CheckedEnds checkedEnds;

    public Buffer() {
        this(new byte[FIRST_CAPACITY], 0);
    }

    private Buffer(byte[] array, int length) {
        this.array = array;
        this.length = length;
    }

    public static Buffer wrap(byte[] bytes) {
        return new Buffer(bytes, bytes.length);
    }

    public static Buffer copyOf(Buffer source, int start, int end) {
        Buffer copy = wrap(source.copy(start, end - start));
        copy.nestedStackEnds = new NestedStackEnds();
        copy.checkedEnds = source.checkedEnds().copyOf(start, end);
        return copy;
    }

    public static Buffer ofPackets() {
        return new Buffer(NOTHING, 0);
    }

    public void point(ByteBuf packet) {
        this.packet = packet;
        this.start = packet.readerIndex();
        this.length = packet.readableBytes();
        clearCheckedEnds();
    }

    // null for bytes that are not a copy of a stack
    public @Nullable NestedStackEnds nestedStackEnds() {
        return nestedStackEnds;
    }

    public CheckedEnds checkedEnds() {
        if (checkedEnds == null) {
            checkedEnds = new CheckedEnds();
        }
        return checkedEnds;
    }

    public int length() {
        return length;
    }

    public byte byteAt(int index) {
        Objects.checkIndex(index, length);
        ByteBuf from = packet;
        return from == null ? array[index] : from.getByte(start + index);
    }

    public short shortAt(int index) {
        Objects.checkFromIndexSize(index, Short.BYTES, length);
        ByteBuf from = packet;
        return from == null ? (short) SHORT.get(array, index) : from.getShort(start + index);
    }

    public int intAt(int index) {
        Objects.checkFromIndexSize(index, Integer.BYTES, length);
        ByteBuf from = packet;
        return from == null ? (int) INT.get(array, index) : from.getInt(start + index);
    }

    public long longAt(int index) {
        Objects.checkFromIndexSize(index, Long.BYTES, length);
        ByteBuf from = packet;
        return from == null ? (long) LONG.get(array, index) : from.getLong(start + index);
    }

    public void longsAt(int index, long[] target, int count) {
        int size = count * Long.BYTES;
        Objects.checkFromIndexSize(index, size, length);
        ByteBuf from = packet;
        if (from != null) {
            from.nioBuffer(start + index, size).asLongBuffer().get(target, 0, count);
            return;
        }
        for (int slot = 0; slot < count; slot++) {
            target[slot] = (long) LONG.get(array, index + slot * Long.BYTES);
        }
    }

    public void bytesAt(int index, byte[] target, int targetIndex, int length) {
        Objects.checkFromIndexSize(index, length, this.length);
        Objects.checkFromIndexSize(targetIndex, length, target.length);
        ByteBuf from = packet;
        if (from == null) {
            System.arraycopy(array, index, target, targetIndex, length);
        } else {
            copy(from, start + index, target, targetIndex, length);
        }
    }

    // netty 4.2 makes an object to copy direct memory out in one call, and none to read it a long at a time
    private static void copy(ByteBuf packet, int index, byte[] target, int targetIndex, int length) {
        if (!packet.isDirect() || length > LONGS_AT_MOST) {
            packet.getBytes(index, target, targetIndex, length);
            return;
        }
        int longs = length & -Long.BYTES;
        for (int read = 0; read < longs; read += Long.BYTES) {
            LONG.set(target, targetIndex + read, packet.getLong(index + read));
        }
        for (int read = longs; read < length; read++) {
            target[targetIndex + read] = packet.getByte(index + read);
        }
    }

    public byte[] copy(int index, int length) {
        Objects.checkFromIndexSize(index, length, this.length);
        byte[] copied = new byte[length];
        bytesAt(index, copied, 0, length);
        return copied;
    }

    public boolean sameBytes(int index, Buffer other, int otherIndex, int length) {
        if (packet != null || other.packet != null) {
            return Arrays.equals(copy(index, length), other.copy(otherIndex, length));
        }
        return Arrays.equals(array, index, index + length, other.array, otherIndex, otherIndex + length);
    }

    public long keyedHash(int index, int length, long key, long otherKey) {
        Objects.checkFromIndexSize(index, length, this.length);
        return packet == null
                ? KeyedHash.of(array, index, length, key, otherKey)
                : KeyedHash.of(copy(index, length), 0, length, key, otherKey);
    }

    // whether these bytes stand somewhere from start up to end
    public boolean contains(byte[] bytes, int start, int end) {
        for (int at = start; at <= end - bytes.length; at++) {
            int same = 0;
            while (same < bytes.length && byteAt(at + same) == bytes[same]) {
                same++;
            }
            if (same == bytes.length) {
                return true;
            }
        }
        return false;
    }

    public void writeInto(ByteBuf target, int index, int length) {
        Objects.checkFromIndexSize(index, length, this.length);
        ByteBuf from = packet;
        if (from == null) {
            target.writeBytes(array, index, length);
        } else {
            target.writeBytes(from, start + index, length);
        }
    }

    public void putByte(int index, int value) {
        reserve(index, Byte.BYTES)[index] = (byte) value;
    }

    public void putShort(int index, int value) {
        SHORT.set(reserve(index, Short.BYTES), index, (short) value);
    }

    public void putInt(int index, int value) {
        INT.set(reserve(index, Integer.BYTES), index, value);
    }

    public void putLong(int index, long value) {
        LONG.set(reserve(index, Long.BYTES), index, value);
    }

    public void putBytes(int index, Buffer source, int sourceIndex, int length) {
        Objects.checkFromIndexSize(sourceIndex, length, source.length);
        source.bytesAt(sourceIndex, reserve(index, length), index, length);
    }

    private byte[] reserve(int index, int size) {
        if (packet != null) {
            throw new UnsupportedOperationException("Cannot write to a packet that came in");
        }
        Objects.checkIndex(index, Integer.MAX_VALUE);
        int end = Math.addExact(index, size);
        if (end > array.length) {
            array = Arrays.copyOf(array, Math.max(end, array.length * 2));
        }
        length = Math.max(length, end);
        clearCheckedEnds();
        return array;
    }

    private void clearCheckedEnds() {
        if (checkedEnds != null) {
            checkedEnds.clear();
        }
    }
}
