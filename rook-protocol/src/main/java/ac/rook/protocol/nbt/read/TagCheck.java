/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt.read;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.nbt.ModifiedUtf8Codec;
import ac.rook.protocol.nbt.NbtLimits;
import ac.rook.protocol.nbt.tag.TagType;
import org.jspecify.annotations.Nullable;

// a step returns where it ended and what it counted in one long, so nothing is allocated
public final class TagCheck {
    private static final ModifiedUtf8Codec STRING = new ModifiedUtf8Codec();
    private static final int LIST_HEAD = Byte.BYTES + Integer.BYTES;
    private static final int NAME_BYTES = 28 + 36;
    private static final long REJECTED = -1;
    // past this count no quota is left, so it stops there and the long stays positive
    private static final long MAX_COUNTED = Integer.MAX_VALUE;

    private final int listBytes;

    public TagCheck(int listBytes) {
        this.listBytes = listBytes;
    }

    public int root(Buffer buffer, int index, int end, NbtLimits limits, boolean compoundOnly) {
        TagType type = typeAt(buffer, index, end);
        if (type == null || type == TagType.END) {
            return type == null ? -1 : index + 1;
        }
        if (compoundOnly && type != TagType.COMPOUND) {
            return -1;
        }
        return next(payload(type, buffer, index + 1, end, limits, 0, 0));
    }

    private @Nullable TagType typeAt(Buffer buffer, int index, int end) {
        if (index >= end) {
            return null;
        }
        return TagType.byId(buffer.byteAt(index));
    }

    private long payload(TagType type, Buffer buffer, int at, int end, NbtLimits limits, int level, long counted) {
        return switch (type) {
            case STRING -> string(buffer, at, end, limits, counted);
            case LIST -> list(buffer, at, end, limits, level, counted);
            case COMPOUND -> compound(buffer, at, end, limits, level, counted);
            case BYTE_ARRAY, INT_ARRAY, LONG_ARRAY -> array(type, buffer, at, end, limits, counted);
            default -> {
                long after = account(limits, counted, type.counted());
                yield after < 0 || end - at < type.size() ? REJECTED : walked(at + type.size(), after);
            }
        };
    }

    private long string(Buffer buffer, int at, int end, NbtLimits limits, long counted) {
        int characters = STRING.checkedCharacters(buffer, at, end);
        if (characters < 0) {
            return REJECTED;
        }
        long after = account(limits, counted, TagType.STRING.counted() + 2L * characters);
        return after < 0 ? REJECTED : walked(STRING.end(buffer, at), after);
    }

    private long array(TagType type, Buffer buffer, int at, int end, NbtLimits limits, long counted) {
        if (end - at < Integer.BYTES) {
            return REJECTED;
        }
        long count = buffer.intAt(at);
        long bytes = count * type.size();
        if (count < 0 || bytes > end - at - Integer.BYTES) {
            return REJECTED;
        }
        long after = account(limits, counted, type.counted() + bytes);
        return after < 0 ? REJECTED : walked(at + Integer.BYTES + (int) bytes, after);
    }

    private long list(Buffer buffer, int at, int end, NbtLimits limits, int level, long counted) {
        if (end - at < LIST_HEAD || level >= limits.depth()) {
            return REJECTED;
        }
        TagType element = TagType.byId(buffer.byteAt(at));
        long count = buffer.intAt(at + Byte.BYTES);
        if (count < 0 || count > end - at - LIST_HEAD) {
            return REJECTED;
        }
        long walked = walked(at + LIST_HEAD, account(limits, counted, listBytes + Integer.BYTES * count));
        if (walked < 0 || count == 0) {
            return walked;
        }
        if (element == null || element == TagType.END) {
            return REJECTED;
        }
        for (long read = 0; read < count && walked >= 0; read++) {
            walked = payload(element, buffer, next(walked), end, limits, level + 1, usage(walked));
        }
        return walked;
    }

    private long compound(Buffer buffer, int at, int end, NbtLimits limits, int level, long counted) {
        if (level >= limits.depth()) {
            return REJECTED;
        }
        long after = account(limits, counted, TagType.COMPOUND.counted());
        if (after < 0) {
            return REJECTED;
        }
        long walked = walked(at, after);
        TagType type = typeAt(buffer, at, end);
        while (type != null && type != TagType.END) {
            int next = next(walked);
            int characters = STRING.checkedCharacters(buffer, next + 1, end);
            if (characters < 0) {
                return REJECTED;
            }
            int value = STRING.end(buffer, next + 1);
            after = account(limits, usage(walked), NAME_BYTES + 2L * characters);
            if (after < 0) {
                return REJECTED;
            }
            walked = payload(type, buffer, value, end, limits, level + 1, after);
            type = walked < 0 ? null : typeAt(buffer, next(walked), end);
        }
        return type == null ? REJECTED : walked(next(walked) + 1, usage(walked));
    }

    // vanilla's NbtAccounter fails a tag whose bytes would take the count past the quota
    private static long account(NbtLimits limits, long counted, long bytes) {
        if (counted < 0 || bytes > limits.quota() - counted) {
            return REJECTED;
        }
        return Math.min(counted + bytes, MAX_COUNTED);
    }

    private static long walked(int next, long counted) {
        return counted < 0 ? REJECTED : counted << Integer.SIZE | next;
    }

    private static int next(long walked) {
        return walked < 0 ? -1 : (int) walked;
    }

    private static long usage(long walked) {
        return walked < 0 ? REJECTED : walked >>> Integer.SIZE;
    }
}
