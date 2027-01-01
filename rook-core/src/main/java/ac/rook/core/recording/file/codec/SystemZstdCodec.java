/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.codec;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;

import java.lang.foreign.MemorySegment;

final class SystemZstdCodec implements Codec {

    public static final int ID = 2;

    private final SystemZstd zstd;
    private final int level;

    public SystemZstdCodec(SystemZstd zstd, int level) {
        this.zstd = zstd;
        this.level = level;
    }

    @Override
    public int id() {
        return ID;
    }

    @Override
    public String name() {
        return "zstd " + zstd.version();
    }

    @Override
    public int compress(byte[] raw, int length, ByteWriter out) {
        int bound = Math.toIntExact(zstd.compressBound(length));
        int at = out.skip(bound);
        MemorySegment into = MemorySegment.ofArray(out.array()).asSlice(at, bound);
        int size = (int) zstd.compress(into, MemorySegment.ofArray(raw).asSlice(0, length), level);
        out.shorten(at + size);
        return size;
    }

    @Override
    public byte[] decompress(ByteReader compressed, int rawLength) {
        int length = compressed.left();
        MemorySegment from = MemorySegment.ofArray(compressed.array()).asSlice(compressed.skip(length), length);
        byte[] raw = new byte[rawLength];
        long written = zstd.decompress(MemorySegment.ofArray(raw), from);
        if (written != rawLength) {
            throw new IllegalStateException("A zstd block decoded to " + written + " bytes, not " + rawLength);
        }
        return raw;
    }
}
