/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.file;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class ByteReader {
    private static final int MAXIMUM_VAR_INT_BYTES = 5;

    private final byte[] bytes;
    private final String file;
    private final CharsetDecoder decoder = StandardCharsets.UTF_8
            .newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT);
    private int position;

    public ByteReader(byte[] bytes, String file) {
        this.bytes = bytes;
        this.file = file;
    }

    public String file() {
        return file;
    }

    public int position() {
        return position;
    }

    public int remaining() {
        return bytes.length - position;
    }

    public boolean isAtEnd() {
        return position == bytes.length;
    }

    public byte readByte() {
        require(1);
        return bytes[position++];
    }

    public int readVarInt() {
        int value = 0;
        for (int index = 0; index < MAXIMUM_VAR_INT_BYTES; index++) {
            byte next = readByte();
            value |= (next & 0x7F) << (7 * index);
            if ((next & 0x80) == 0) {
                return value;
            }
        }
        throw malformed("has a VarInt longer than " + MAXIMUM_VAR_INT_BYTES + " bytes");
    }

    public int readCount() {
        int count = readVarInt();
        if (count < 0 || count > remaining()) {
            throw malformed("has a count of " + count + " with " + remaining() + " bytes left");
        }
        return count;
    }

    public int readReference(int poolSize) {
        int reference = readVarInt();
        if (reference < 0 || reference >= poolSize) {
            throw malformed("refers to " + reference + " in a pool of " + poolSize);
        }
        return reference;
    }

    public float readFloat() {
        return Float.intBitsToFloat(readFourBytes());
    }

    public double readDouble() {
        long high = readFourBytes() & 0xFFFFFFFFL;
        long low = readFourBytes() & 0xFFFFFFFFL;
        return Double.longBitsToDouble(high << 32 | low);
    }

    public String readText() {
        int length = readCount();
        ByteBuffer text = ByteBuffer.wrap(bytes, position, length);
        position += length;
        try {
            return decoder.decode(text).toString();
        } catch (CharacterCodingException exception) {
            throw new IllegalArgumentException("Malformed UTF-8 in " + file, exception);
        }
    }

    public byte[] readBytes() {
        int length = readCount();
        byte[] read = Arrays.copyOfRange(bytes, position, position + length);
        position += length;
        return read;
    }

    public void requireEnd() {
        if (!isAtEnd()) {
            throw malformed("has " + remaining() + " bytes after its end");
        }
    }

    public IllegalArgumentException malformed(String problem) {
        return new IllegalArgumentException("Malformed " + file + " at byte " + position + ", it " + problem);
    }

    public IllegalArgumentException malformed(String problem, Exception cause) {
        return new IllegalArgumentException("Malformed " + file + " at byte " + position + ", it " + problem, cause);
    }

    private int readFourBytes() {
        require(4);
        int value = (bytes[position] & 0xFF) << 24
                | (bytes[position + 1] & 0xFF) << 16
                | (bytes[position + 2] & 0xFF) << 8
                | (bytes[position + 3] & 0xFF);
        position += 4;
        return value;
    }

    private void require(int count) {
        if (count > remaining()) {
            throw new IllegalArgumentException(
                    "Unexpected end of " + file + " after " + bytes.length + " bytes, " + count + " more needed");
        }
    }
}
