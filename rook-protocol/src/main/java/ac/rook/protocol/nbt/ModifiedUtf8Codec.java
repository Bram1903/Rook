/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;

public final class ModifiedUtf8Codec implements Codec<String> {
    private static final int MAX_BYTES = 0xFFFF;
    private static final int LENGTH = Short.BYTES;
    private static final int CONTINUATION_MASK = 0xC0;
    private static final int CONTINUATION = 0x80;
    private static final int CONTINUATIONS_MASK = 0xC0C0;
    private static final int CONTINUATIONS = 0x8080;
    private static final long HIGH_BITS = 0x8080808080808080L;

    // vanilla reads with DataInput.readUTF, which takes an overlong form and a lone surrogate as they are
    @Override
    public int skip(Buffer buffer, int index, int end) {
        if (end - index < LENGTH) {
            return -1;
        }
        int stop = index + LENGTH + length(buffer, index);
        if (stop > end) {
            return -1;
        }
        int at = index + LENGTH;
        while (at < stop) {
            int size = sequence(buffer.byteAt(at));
            if (size < 0 || at + size > stop) {
                return -1;
            }
            for (int next = 1; next < size; next++) {
                if ((buffer.byteAt(at + next) & CONTINUATION_MASK) != CONTINUATION) {
                    return -1;
                }
            }
            at += size;
        }
        return stop;
    }

    // the check of skip and the count of characters in one walk, eight plain bytes at a time: -1, or the characters
    public int checkedCharacters(Buffer buffer, int index, int end) {
        if (end - index < LENGTH) {
            return -1;
        }
        int stop = index + LENGTH + length(buffer, index);
        if (stop > end) {
            return -1;
        }
        int at = index + LENGTH;
        int characters = 0;
        while (at < stop) {
            if (stop - at >= Long.BYTES) {
                long word = buffer.longAt(at);
                if ((word & HIGH_BITS) == 0) {
                    at += Long.BYTES;
                    characters += Long.BYTES;
                    continue;
                }
                int size = sequence((byte) (word >>> 56));
                boolean whole = size == 1
                        || size == 2 && (word >>> 48 & CONTINUATION_MASK) == CONTINUATION
                        || size == 3 && (word >>> 40 & CONTINUATIONS_MASK) == CONTINUATIONS;
                if (!whole) {
                    return -1;
                }
                at += size;
                characters++;
                continue;
            }
            int size = sequence(buffer.byteAt(at));
            if (size < 0 || at + size > stop) {
                return -1;
            }
            for (int next = 1; next < size; next++) {
                if ((buffer.byteAt(at + next) & CONTINUATION_MASK) != CONTINUATION) {
                    return -1;
                }
            }
            at += size;
            characters++;
        }
        return characters;
    }

    public int end(Buffer buffer, int index) {
        return index + LENGTH + length(buffer, index);
    }

    public int characters(Buffer buffer, int index) {
        int stop = index + LENGTH + length(buffer, index);
        int characters = 0;
        for (int at = index + LENGTH; at < stop; at += sequence(buffer.byteAt(at))) {
            characters++;
        }
        return characters;
    }

    @Override
    public String decode(Buffer buffer, int index) {
        int stop = index + LENGTH + length(buffer, index);
        StringBuilder text = new StringBuilder(stop - index - LENGTH);
        int at = index + LENGTH;
        while (at < stop) {
            int first = buffer.byteAt(at) & 0xFF;
            int size = sequence(buffer.byteAt(at));
            int character = switch (size) {
                case 1 -> first;
                case 2 -> (first & 0x1F) << 6 | (buffer.byteAt(at + 1) & 0x3F);
                default -> (first & 0x0F) << 12 | (buffer.byteAt(at + 1) & 0x3F) << 6 | (buffer.byteAt(at + 2) & 0x3F);
            };
            text.append((char) character);
            at += size;
        }
        return text.toString();
    }

    @Override
    public int encode(Buffer buffer, int index, String value) {
        int length = encodedLength(value);
        if (length > MAX_BYTES) {
            throw new IllegalArgumentException(
                    "Expected a string of at most " + MAX_BYTES + " bytes in NBT but got " + length);
        }
        buffer.putShort(index, length);
        int at = index + LENGTH;
        for (int position = 0; position < value.length(); position++) {
            char character = value.charAt(position);
            switch (width(character)) {
                case 1 -> buffer.putByte(at, character);
                case 2 -> {
                    buffer.putByte(at, 0xC0 | character >> 6);
                    buffer.putByte(at + 1, CONTINUATION | (character & 0x3F));
                }
                default -> {
                    buffer.putByte(at, 0xE0 | character >> 12);
                    buffer.putByte(at + 1, CONTINUATION | (character >> 6 & 0x3F));
                    buffer.putByte(at + 2, CONTINUATION | (character & 0x3F));
                }
            }
            at += width(character);
        }
        return at;
    }

    private static int encodedLength(String value) {
        int length = 0;
        for (int position = 0; position < value.length(); position++) {
            length += width(value.charAt(position));
        }
        return length;
    }

    // the character zero takes two bytes, so a string never holds a zero byte
    private static int width(char character) {
        if (character >= 0x01 && character <= 0x7F) {
            return 1;
        }
        return character <= 0x7FF ? 2 : 3;
    }

    private static int length(Buffer buffer, int index) {
        return buffer.shortAt(index) & 0xFFFF;
    }

    private static int sequence(byte first) {
        return switch ((first & 0xFF) >> 4) {
            case 0, 1, 2, 3, 4, 5, 6, 7 -> 1;
            case 12, 13 -> 2;
            case 14 -> 3;
            default -> -1;
        };
    }
}
