/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt.tag;

import org.jspecify.annotations.Nullable;

public enum TagType {
    END(0, 0, 0),
    BYTE(1, Byte.BYTES, 9),
    SHORT(2, Short.BYTES, 10),
    INT(3, Integer.BYTES, 12),
    LONG(4, Long.BYTES, 16),
    FLOAT(5, Float.BYTES, 12),
    DOUBLE(6, Double.BYTES, 16),
    BYTE_ARRAY(7, Byte.BYTES, 24),
    STRING(8, 0, 36),
    LIST(9, 0, 0),
    COMPOUND(10, 0, 48),
    INT_ARRAY(11, Integer.BYTES, 24),
    LONG_ARRAY(12, Long.BYTES, 24);

    private static final TagType[] BY_ID = values();

    private final int id;
    private final int size;
    private final int counted;

    TagType(int id, int size, int counted) {
        this.id = id;
        this.size = size;
        this.counted = counted;
    }

    public static @Nullable TagType byId(int id) {
        return id >= 0 && id < BY_ID.length ? BY_ID[id] : null;
    }

    public static TagType of(Tag tag) {
        return switch (tag) {
            case ByteTag byteTag -> BYTE;
            case ShortTag shortTag -> SHORT;
            case IntTag intTag -> INT;
            case LongTag longTag -> LONG;
            case FloatTag floatTag -> FLOAT;
            case DoubleTag doubleTag -> DOUBLE;
            case ByteArrayTag byteArrayTag -> BYTE_ARRAY;
            case StringTag stringTag -> STRING;
            case ListTag listTag -> LIST;
            case CompoundTag compoundTag -> COMPOUND;
            case IntArrayTag intArrayTag -> INT_ARRAY;
            case LongArrayTag longArrayTag -> LONG_ARRAY;
        };
    }

    public int id() {
        return id;
    }

    public int size() {
        return size;
    }

    public int counted() {
        return counted;
    }
}
