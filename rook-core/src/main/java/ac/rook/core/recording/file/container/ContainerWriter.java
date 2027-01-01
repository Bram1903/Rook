/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.container;

import ac.rook.core.recording.bytes.ByteWriter;
import lombok.Getter;

import java.io.IOException;
import java.io.OutputStream;
import java.util.zip.CRC32C;

public final class ContainerWriter implements AutoCloseable {

    private final OutputStream out;
    private final CRC32C checksum = new CRC32C();
    private final ByteWriter head = new ByteWriter();

    @Getter
    private long written;

    private ContainerWriter(OutputStream out, long written) {
        this.out = out;
        this.written = written;
    }

    public static ContainerWriter start(OutputStream out) throws IOException {
        out.write(Container.MAGIC);
        out.write(Container.VERSION);
        out.flush();
        return new ContainerWriter(out, Container.FIRST_RECORD);
    }

    public static ContainerWriter append(OutputStream out, long written) {
        return new ContainerWriter(out, written);
    }

    public long record(int kind, ByteWriter body) throws IOException {
        long start = written;
        head.clear();
        head.bytes(Container.MARKER);
        head.varLong(kind);
        head.varLong(body.length());
        checksum.reset();
        checksum.update(head.array(), Container.MARKER.length, head.length() - Container.MARKER.length);
        checksum.update(body.array(), 0, body.length());
        out.write(head.array(), 0, head.length());
        out.write(body.array(), 0, body.length());
        int value = (int) checksum.getValue();
        for (int shift = 0; shift < Integer.SIZE; shift += Byte.SIZE) {
            out.write(value >>> shift);
        }
        out.flush();
        written += head.length() + body.length() + Container.CHECKSUM_BYTES;
        return start;
    }

    @Override
    public void close() throws IOException {
        out.close();
    }
}
