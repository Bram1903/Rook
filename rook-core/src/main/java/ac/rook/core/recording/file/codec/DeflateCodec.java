/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.codec;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;

import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public final class DeflateCodec implements Codec {

    public static final int ID = 1;
    private static final int LEVEL = 2;
    private static final boolean NOWRAP = true;

    private final Deflater deflater = new Deflater(LEVEL, NOWRAP);
    private final byte[] buffer = new byte[1 << 13];

    @Override
    public int id() {
        return ID;
    }

    @Override
    public String name() {
        return "deflate";
    }

    @Override
    public int compress(byte[] raw, int length, ByteWriter out) {
        deflater.reset();
        deflater.setInput(raw, 0, length);
        deflater.finish();
        int before = out.length();
        while (!deflater.finished()) {
            int written = deflater.deflate(buffer);
            out.bytes(buffer, 0, written);
        }
        return out.length() - before;
    }

    @Override
    public byte[] decompress(ByteReader compressed, int rawLength) {
        Inflater inflater = new Inflater(NOWRAP);
        try {
            int length = compressed.left();
            inflater.setInput(compressed.array(), compressed.skip(length), length);
            byte[] raw = new byte[rawLength];
            int read = inflate(inflater, raw, rawLength);
            if (read != rawLength) {
                throw new IllegalStateException("A deflate block decoded to " + read + " bytes, not " + rawLength);
            }
            return raw;
        } catch (DataFormatException corrupt) {
            throw new IllegalStateException("A deflate block does not decode: " + corrupt.getMessage(), corrupt);
        } finally {
            inflater.end();
        }
    }

    private static int inflate(Inflater inflater, byte[] into, int rawLength) throws DataFormatException {
        int read = 0;
        while (read < rawLength && !inflater.finished()) {
            int inflated = inflater.inflate(into, read, rawLength - read);
            boolean stuck = inflated == 0 && (inflater.needsInput() || inflater.needsDictionary());
            if (stuck) {
                throw new IllegalStateException("A deflate block ended " + (rawLength - read) + " bytes short");
            }
            read += inflated;
        }
        return read;
    }
}
