/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.container;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public interface FileBytes extends AutoCloseable {

    static FileBytes of(Path path) throws IOException {
        FileChannel file = FileChannel.open(path, StandardOpenOption.READ);
        return new FileBytes() {

            @Override
            public long size() throws IOException {
                return file.size();
            }

            @Override
            public int read(ByteBuffer into, long from) throws IOException {
                return file.read(into, from);
            }

            @Override
            public void close() throws IOException {
                file.close();
            }
        };
    }

    long size() throws IOException;

    int read(ByteBuffer into, long from) throws IOException;

    @Override
    void close() throws IOException;
}
