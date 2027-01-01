/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.folder;

import ac.rook.core.recording.file.container.FileBytes;
import ac.rook.plugin.storage.object.TransferTimeout;

import java.io.IOException;
import java.nio.ByteBuffer;

record MountedBytes(MountCalls calls, FileBytes bytes) implements FileBytes {

    @Override
    public long size() throws IOException {
        return calls.call(TransferTimeout.of(0), bytes::size);
    }

    // into a buffer of its own, since a read that is late would still write into the other
    @Override
    public int read(ByteBuffer into, long from) throws IOException {
        ByteBuffer part = ByteBuffer.allocate(into.remaining());
        int count = calls.call(TransferTimeout.of(part.capacity()), () -> bytes.read(part, from));
        into.put(part.flip());
        return count;
    }

    @Override
    public void close() throws IOException {
        calls.run(TransferTimeout.of(0), bytes::close);
    }
}
