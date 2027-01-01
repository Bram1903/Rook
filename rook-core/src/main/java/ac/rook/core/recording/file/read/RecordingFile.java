/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.read;

import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.batch.BatchHeader;
import ac.rook.core.recording.file.batch.IndexedBatch;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.codec.DeflateCodec;
import ac.rook.core.recording.file.container.ContainerReader;
import ac.rook.core.recording.file.read.batch.EventReader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// reads the batches of a file in any order, on one thread at a time
public final class RecordingFile implements AutoCloseable {

    private static final long MAX_PAYLOAD_BYTES = 8L << 20;

    private final ContainerReader file;
    private final FileScan scan;
    private final EventReader events;
    private long firstDamaged;
    private int lastRead = -1;

    private RecordingFile(ContainerReader file, FileScan scan, Codecs codecs) throws IOException {
        this.file = file;
        this.scan = scan;
        this.events = new EventReader(file, scan, codecs, MAX_PAYLOAD_BYTES);
        this.firstDamaged = scan.firstDamaged();
    }

    static RecordingFile open(Path path, Codecs codecs, DeflateCodec deflate) throws IOException {
        ContainerReader file = ContainerReader.open(path);
        try {
            return new RecordingFile(file, FileScan.byIndex(file, deflate), codecs);
        } catch (IOException | RuntimeException failure) {
            file.close();
            throw failure;
        }
    }

    public FileRecord.Header header() throws IOException {
        return scan.header();
    }

    public int batches() {
        return scan.batches().size();
    }

    public BatchHeader header(int batch) {
        return scan.batches().get(batch).header();
    }

    public List<FileRecord> records(int batch) throws IOException {
        IndexedBatch indexed = scan.batches().get(batch);
        List<FileRecord> records = new ArrayList<>(indexed.header().events());
        if (batch <= lastRead) {
            events.renewLimit();
        }
        lastRead = batch;
        if (!events.read(indexed, records)) {
            firstDamaged = Math.min(firstDamaged, indexed.start());
        }
        return records;
    }

    public boolean closed() {
        return scan.end() != null;
    }

    // the time of the first loss found so far. The times of two batches can overlap, so what happened a moment before
    // it may be lost too
    public Optional<Long> damagedNanos() throws IOException {
        return firstDamaged == FileScan.NOT_DAMAGED ? Optional.empty() : Optional.of(scan.nanosAt(firstDamaged));
    }

    public boolean damagedBefore(int batch) {
        return firstDamaged < scan.batches().get(batch).start();
    }

    @Override
    public void close() throws IOException {
        file.close();
    }
}
