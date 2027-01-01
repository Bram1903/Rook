/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt.read;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.nbt.ModifiedUtf8Codec;
import ac.rook.protocol.nbt.tag.ByteArrayTag;
import ac.rook.protocol.nbt.tag.ByteTag;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.DoubleTag;
import ac.rook.protocol.nbt.tag.FloatTag;
import ac.rook.protocol.nbt.tag.IntArrayTag;
import ac.rook.protocol.nbt.tag.IntTag;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.LongArrayTag;
import ac.rook.protocol.nbt.tag.LongTag;
import ac.rook.protocol.nbt.tag.ShortTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.nbt.tag.TagType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class TagReader {

    private static final ModifiedUtf8Codec STRING = new ModifiedUtf8Codec();
    private static final String WRAPPER = "";

    private final Buffer buffer;
    private final boolean unwrapsLists;
    private int at;

    public TagReader(Buffer buffer, int index, boolean unwrapsLists) {
        this.buffer = buffer;
        this.unwrapsLists = unwrapsLists;
        this.at = index;
    }

    public @Nullable Tag root() {
        TagType type = type();
        return type == TagType.END ? null : payload(type);
    }

    private Tag payload(TagType type) {
        return switch (type) {
            case BYTE -> new ByteTag(buffer.byteAt(pass(Byte.BYTES)));
            case SHORT -> new ShortTag(buffer.shortAt(pass(Short.BYTES)));
            case INT -> new IntTag(buffer.intAt(pass(Integer.BYTES)));
            case LONG -> new LongTag(buffer.longAt(pass(Long.BYTES)));
            case FLOAT -> new FloatTag(Float.intBitsToFloat(buffer.intAt(pass(Float.BYTES))));
            case DOUBLE -> new DoubleTag(Double.longBitsToDouble(buffer.longAt(pass(Double.BYTES))));
            case STRING -> new StringTag(string());
            case BYTE_ARRAY -> bytes();
            case INT_ARRAY -> ints();
            case LONG_ARRAY -> longs();
            case LIST -> list();
            case COMPOUND -> compound();
            case END -> throw new IllegalStateException("Expected a value but got the end of a compound");
        };
    }

    private Tag list() {
        int element = pass(Byte.BYTES);
        int count = buffer.intAt(pass(Integer.BYTES));
        List<Tag> tags = new ArrayList<>(count);
        if (count == 0) {
            return new ListTag(tags);
        }
        TagType type = type(element);
        for (int index = 0; index < count; index++) {
            tags.add(unwrapped(payload(type)));
        }
        return new ListTag(tags);
    }

    // vanilla takes a compound of one entry named "" in a list for the entry itself
    private Tag unwrapped(Tag tag) {
        if (!unwrapsLists || !(tag instanceof CompoundTag compound) || compound.size() != 1) {
            return tag;
        }
        Tag wrapped = compound.get(WRAPPER);
        return wrapped != null ? wrapped : tag;
    }

    private Tag compound() {
        CompoundTag.Builder compound = CompoundTag.builder();
        for (TagType type = type(); type != TagType.END; type = type()) {
            compound.put(string(), payload(type));
        }
        return compound.build();
    }

    private Tag bytes() {
        byte[] values = new byte[buffer.intAt(pass(Integer.BYTES))];
        buffer.bytesAt(pass(values.length), values, 0, values.length);
        return ByteArrayTag.of(values);
    }

    private Tag ints() {
        int[] values = new int[buffer.intAt(pass(Integer.BYTES))];
        for (int index = 0; index < values.length; index++) {
            values[index] = buffer.intAt(pass(Integer.BYTES));
        }
        return IntArrayTag.of(values);
    }

    private Tag longs() {
        long[] values = new long[buffer.intAt(pass(Integer.BYTES))];
        for (int index = 0; index < values.length; index++) {
            values[index] = buffer.longAt(pass(Long.BYTES));
        }
        return LongArrayTag.of(values);
    }

    private String string() {
        int index = at;
        at = STRING.skip(buffer, index, buffer.length());
        return STRING.decode(buffer, index);
    }

    private TagType type() {
        return type(pass(Byte.BYTES));
    }

    private TagType type(int index) {
        return Objects.requireNonNull(TagType.byId(buffer.byteAt(index)));
    }

    private int pass(int bytes) {
        int index = at;
        at += bytes;
        return index;
    }
}
