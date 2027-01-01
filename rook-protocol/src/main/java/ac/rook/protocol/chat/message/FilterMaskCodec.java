/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.message;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ByteArrayCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.util.BitSet;
import java.util.List;

public final class FilterMaskCodec implements Codec<FilterMask> {
    private static final NumberCodec COUNT = new VarIntCodec();
    private static final Codec<byte[]> BYTES = new ByteArrayCodec(Integer.MAX_VALUE);
    private static final List<FilterMask.Type> TYPES =
            List.of(FilterMask.Type.PASS_THROUGH, FilterMask.Type.FULLY_FILTERED, FilterMask.Type.PARTIALLY_FILTERED);

    private final Codec<FilterMask.Type> type;
    private final boolean longs;

    private FilterMaskCodec(OutOfBounds unknownType, boolean longs) {
        this.type = new ConstantCodec<>(new VarIntCodec(), unknownType, TYPES);
        this.longs = longs;
    }

    // before 26.3 the client fails on a type it does not know, and the mask is sent as longs
    public static FilterMaskCodec ofLongs() {
        return new FilterMaskCodec(OutOfBounds.REJECT, true);
    }

    public static FilterMaskCodec ofBytes() {
        return new FilterMaskCodec(OutOfBounds.ZERO, false);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = type.skip(buffer, index, end);
        if (at < 0 || type.decode(buffer, index) != FilterMask.Type.PARTIALLY_FILTERED) {
            return at;
        }
        return longs ? skipLongs(buffer, at, end) : BYTES.skip(buffer, at, end);
    }

    @Override
    public FilterMask decode(Buffer buffer, int index) {
        FilterMask.Type sent = type.decode(buffer, index);
        if (sent == FilterMask.Type.PASS_THROUGH) {
            return FilterMask.PASS_THROUGH;
        }
        if (sent == FilterMask.Type.FULLY_FILTERED) {
            return FilterMask.FULLY_FILTERED;
        }
        int at = type.skip(buffer, index, buffer.length());
        return FilterMask.partiallyFiltered(
                longs ? BitSet.valueOf(longs(buffer, at)) : BitSet.valueOf(BYTES.decode(buffer, at)));
    }

    @Override
    public int encode(Buffer buffer, int index, FilterMask value) {
        int at = type.encode(buffer, index, value.type());
        if (value.type() != FilterMask.Type.PARTIALLY_FILTERED) {
            return at;
        }
        BitSet mask = value.mask();
        return longs ? encodeLongs(buffer, at, mask.toLongArray()) : BYTES.encode(buffer, at, mask.toByteArray());
    }

    private static int skipLongs(Buffer buffer, int index, int end) {
        int at = COUNT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long count = COUNT.decode(buffer, index);
        return count < 0 || count > (end - at) / Long.BYTES ? -1 : at + (int) count * Long.BYTES;
    }

    private static long[] longs(Buffer buffer, int index) {
        int count = (int) COUNT.decode(buffer, index);
        int at = COUNT.skip(buffer, index, buffer.length());
        long[] sent = new long[count];
        for (int read = 0; read < count; read++) {
            sent[read] = buffer.longAt(at + read * Long.BYTES);
        }
        return sent;
    }

    private static int encodeLongs(Buffer buffer, int index, long[] mask) {
        int at = COUNT.encode(buffer, index, mask.length);
        for (long next : mask) {
            buffer.putLong(at, next);
            at += Long.BYTES;
        }
        return at;
    }
}
