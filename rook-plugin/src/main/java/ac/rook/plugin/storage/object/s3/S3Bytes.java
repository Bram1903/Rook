/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3;

import ac.rook.core.recording.file.container.FileBytes;

import java.io.IOException;
import java.nio.ByteBuffer;

// reads parts of a file in a bucket, a larger one at once since each is a request
final class S3Bytes implements FileBytes {

    static final int PART = 64 << 10;

    private final PartReader reader;
    private final long size;
    private byte[] part;
    private long partStart;

    S3Bytes(PartReader reader, long size, byte[] start) {
        this.reader = reader;
        this.size = size;
        this.part = start;
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public int read(ByteBuffer into, long from) throws IOException {
        if (from >= size) {
            return -1;
        }
        if (from < partStart || from >= partStart + part.length) {
            // what is near the end is mostly read with the end
            partStart = Math.max(0, Math.min(from, size - PART));
            part = reader.read(partStart, (int) Math.min(PART, size - partStart));
        }
        int at = (int) (from - partStart);
        int count = Math.min(into.remaining(), part.length - at);
        if (count <= 0) {
            return -1;
        }
        into.put(part, at, count);
        return count;
    }

    @Override
    public void close() {}

    @FunctionalInterface
    interface PartReader {

        byte[] read(long from, int count) throws IOException;
    }
}
