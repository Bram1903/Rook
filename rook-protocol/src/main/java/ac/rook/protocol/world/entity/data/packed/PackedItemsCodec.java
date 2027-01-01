/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.packed;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.world.entity.data.serializer.ProtocolSerializers;

import java.util.ArrayList;
import java.util.List;

public final class PackedItemsCodec {
    public static final int ABSENT = -1;
    public static final int UNREADABLE = -2;

    private static final NumberCodec SERIALIZER = new VarIntCodec();
    private static final int END = 0xFF;

    private final ProtocolSerializers serializers;

    public PackedItemsCodec(ProtocolSerializers serializers) {
        this.serializers = serializers;
    }

    // data that cannot be read to its end marker is taken to the end, as it ends every packet that carries it
    public int end(Buffer buffer, int index, int end) {
        int at = index;
        while (at >= 0 && at < end) {
            if (endsAt(buffer, at)) {
                return at + Byte.BYTES;
            }
            at = valueEnd(buffer, at, end);
        }
        return end;
    }

    public PackedItemList read(Buffer buffer, int index, int end) {
        int length = end - index;
        Buffer copy = new Buffer();
        copy.putBytes(0, buffer, index, length);
        List<PackedItem> items = new ArrayList<>();
        int at = 0;
        while (at < length) {
            if (endsAt(copy, at)) {
                return new PackedItemList(items, null);
            }
            int serializer = serializer(copy, at, length);
            int stop = valueEnd(copy, at, length);
            if (stop < 0) {
                return new PackedItemList(items, new UndecodedRest(copy, at, length, unreadable(copy, at, serializer)));
            }
            items.add(new PackedItem(index(copy, at), serializer, copy, valueStart(copy, at, length), stop));
            at = stop;
        }
        return new PackedItemList(
                items, new UndecodedRest(copy, at, length, "the end of the data, which has no end marker"));
    }

    public int last(Buffer buffer, int index, int end, int dataIndex) {
        int found = ABSENT;
        int at = index;
        while (at < end) {
            if (endsAt(buffer, at)) {
                return found;
            }
            int stop = valueEnd(buffer, at, end);
            if (stop < 0) {
                break;
            }
            if (index(buffer, at) == dataIndex) {
                found = at;
            }
            at = stop;
        }
        return found == ABSENT ? UNREADABLE : found;
    }

    public int serializer(Buffer buffer, int item, int end) {
        int at = item + Byte.BYTES;
        if (SERIALIZER.skip(buffer, at, end) < 0) {
            return -1;
        }
        long sent = SERIALIZER.decode(buffer, at);
        return sent < 0 || sent > Integer.MAX_VALUE ? -1 : (int) sent;
    }

    public int valueStart(Buffer buffer, int item, int end) {
        return SERIALIZER.skip(buffer, item + Byte.BYTES, end);
    }

    private static boolean endsAt(Buffer buffer, int index) {
        return index(buffer, index) == END;
    }

    private static int index(Buffer buffer, int item) {
        return Byte.toUnsignedInt(buffer.byteAt(item));
    }

    public int write(Buffer buffer, int index, PackedItemList packed) {
        int at = index;
        for (PackedItem item : packed.items()) {
            buffer.putByte(at, item.index());
            at = SERIALIZER.encode(buffer, at + Byte.BYTES, item.serializer());
            int length = item.end() - item.start();
            buffer.putBytes(at, item.bytes(), item.start(), length);
            at += length;
        }
        UndecodedRest rest = packed.rest();
        if (rest == null) {
            buffer.putByte(at, END);
            return at + Byte.BYTES;
        }
        int length = rest.end() - rest.start();
        buffer.putBytes(at, rest.bytes(), rest.start(), length);
        return at + length;
    }

    private int valueEnd(Buffer buffer, int at, int end) {
        int serializer = serializer(buffer, at, end);
        NullableCodec<?> codec = serializer < 0 ? null : serializers.codec(serializer);
        int start = valueStart(buffer, at, end);
        if (codec == null || start < 0) {
            return -1;
        }
        return codec.skip(buffer, start, end);
    }

    private String unreadable(Buffer buffer, int at, int serializer) {
        String name = serializers.name(serializer);
        String index = " at index " + index(buffer, at);
        return name == null ? "unknown serializer " + serializer + index : "an unreadable " + name + index;
    }
}
