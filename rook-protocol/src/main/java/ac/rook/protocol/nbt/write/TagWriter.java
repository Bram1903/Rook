/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt.write;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.nbt.ModifiedUtf8Codec;
import ac.rook.protocol.nbt.NbtLimits;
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

import java.util.List;

public final class TagWriter {
    private static final ModifiedUtf8Codec STRING = new ModifiedUtf8Codec();

    private final ListElements elements;
    private final int depth;

    public TagWriter(boolean wrapsLists, NbtLimits limits) {
        this.elements = new ListElements(wrapsLists);
        this.depth = limits.depth();
    }

    public int root(Buffer buffer, int index, @Nullable Tag tag, boolean compoundOnly) {
        if (tag == null) {
            buffer.putByte(index, TagType.END.id());
            return index + 1;
        }
        TagType type = TagType.of(tag);
        if (compoundOnly && type != TagType.COMPOUND) {
            throw new IllegalArgumentException("Expected a compound here but got " + type);
        }
        buffer.putByte(index, type.id());
        return payload(tag, buffer, index + 1, 0);
    }

    private int payload(Tag tag, Buffer buffer, int at, int open) {
        return switch (tag) {
            case ByteTag(byte value) -> {
                buffer.putByte(at, value);
                yield at + Byte.BYTES;
            }
            case ShortTag(short value) -> {
                buffer.putShort(at, value);
                yield at + Short.BYTES;
            }
            case IntTag(int value) -> {
                buffer.putInt(at, value);
                yield at + Integer.BYTES;
            }
            case LongTag(long value) -> {
                buffer.putLong(at, value);
                yield at + Long.BYTES;
            }
            case FloatTag(float value) -> {
                buffer.putInt(at, Float.floatToRawIntBits(value));
                yield at + Float.BYTES;
            }
            case DoubleTag(double value) -> {
                buffer.putLong(at, Double.doubleToRawLongBits(value));
                yield at + Double.BYTES;
            }
            case StringTag(String value) -> STRING.encode(buffer, at, value);
            case ByteArrayTag array -> bytes(array, buffer, at);
            case IntArrayTag array -> ints(array, buffer, at);
            case LongArrayTag array -> longs(array, buffer, at);
            case ListTag list -> list(list, buffer, at, deeper(open));
            case CompoundTag compound -> compound(compound, buffer, at, deeper(open));
        };
    }

    private int list(ListTag list, Buffer buffer, int at, int open) {
        List<Tag> tags = list.tags();
        TagType element = elements.type(tags);
        buffer.putByte(at, element.id());
        buffer.putInt(at + Byte.BYTES, tags.size());
        int next = at + Byte.BYTES + Integer.BYTES;
        for (Tag tag : tags) {
            next = payload(elements.wrapped(element, tag), buffer, next, open);
        }
        return next;
    }

    private int compound(CompoundTag compound, Buffer buffer, int at, int open) {
        int next = at;
        for (String name : compound.names()) {
            Tag tag = compound.get(name);
            if (tag == null) {
                continue;
            }
            buffer.putByte(next, TagType.of(tag).id());
            next = payload(tag, buffer, STRING.encode(buffer, next + 1, name), open);
        }
        buffer.putByte(next, TagType.END.id());
        return next + 1;
    }

    private int deeper(int open) {
        if (open >= depth) {
            throw new IllegalArgumentException("Cannot nest a tag deeper than " + depth);
        }
        return open + 1;
    }

    private static int bytes(ByteArrayTag array, Buffer buffer, int at) {
        buffer.putInt(at, array.size());
        for (int index = 0; index < array.size(); index++) {
            buffer.putByte(at + Integer.BYTES + index, array.get(index));
        }
        return at + Integer.BYTES + array.size();
    }

    private static int ints(IntArrayTag array, Buffer buffer, int at) {
        buffer.putInt(at, array.size());
        for (int index = 0; index < array.size(); index++) {
            buffer.putInt(at + Integer.BYTES + index * Integer.BYTES, array.get(index));
        }
        return at + Integer.BYTES + array.size() * Integer.BYTES;
    }

    private static int longs(LongArrayTag array, Buffer buffer, int at) {
        buffer.putInt(at, array.size());
        for (int index = 0; index < array.size(); index++) {
            buffer.putLong(at + Integer.BYTES + index * Long.BYTES, array.get(index));
        }
        return at + Integer.BYTES + array.size() * Long.BYTES;
    }
}
