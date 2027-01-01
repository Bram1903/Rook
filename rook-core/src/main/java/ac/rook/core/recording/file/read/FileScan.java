/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.read;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.file.FileClock;
import ac.rook.core.recording.file.FileEntries;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.batch.BatchIndex;
import ac.rook.core.recording.file.batch.IndexedBatch;
import ac.rook.core.recording.file.codec.DeflateCodec;
import ac.rook.core.recording.file.container.ContainerReader;
import ac.rook.core.recording.file.container.record.EntriesBody;
import ac.rook.core.recording.file.container.record.Footer;
import ac.rook.core.recording.file.container.record.RecordKind;
import ac.rook.core.recording.file.container.record.StoredRecord;
import ac.rook.core.recording.file.read.batch.Batch;
import ac.rook.core.recording.file.schema.Schema;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// everything of a file but its events, with every checksum tested. What is damaged is left out and its start is in
// damagedAt
@Getter
public final class FileScan {

    public static final long NOT_DAMAGED = Long.MAX_VALUE;

    private static final int MAX_RECORDS = 1 << 18;

    private final DeflateCodec deflate;
    private final Map<Integer, Schema> schemas = new HashMap<>();
    private final List<byte[]> schemaBodies = new ArrayList<>();
    private final List<IndexedBatch> batches = new ArrayList<>();
    private final List<Long> damagedAt = new ArrayList<>();
    private FileRecord.@Nullable Header header;
    private FileRecord.@Nullable End end;
    private FileClock clock = new FileClock(1);
    private long lastRecordEnd;

    private FileScan(DeflateCodec deflate) {
        this.deflate = deflate;
    }

    public static FileScan of(ContainerReader file, DeflateCodec deflate) throws IOException {
        FileScan scan = new FileScan(deflate);
        scan.read(file, file.firstRecord());
        return scan;
    }

    public static FileScan byIndex(ContainerReader file, DeflateCodec deflate) throws IOException {
        Optional<Footer> places = file.end();
        Optional<StoredRecord> index =
                places.isPresent() ? file.at(places.get().index(), RecordKind.INDEX) : Optional.empty();
        FileScan scan = new FileScan(deflate);
        return index.isPresent() && scan.readTail(file, index.get()) ? scan : of(file, deflate);
    }

    public FileRecord.Header header() throws IOException {
        if (header == null) {
            throw new IOException("The recording has no header");
        }
        return header;
    }

    public long firstDamaged() {
        return damagedAt.isEmpty() ? NOT_DAMAGED : damagedAt.getFirst();
    }

    public long nanosAt(long start) throws IOException {
        long nanos = header().nanos();
        for (IndexedBatch batch : batches) {
            if (batch.start() > start) {
                break;
            }
            long duration = batch.start() == start ? 0 : batch.header().duration();
            nanos = Math.max(nanos, clock.nanos(batch.header().firstTime() + duration));
        }
        return nanos;
    }

    // the header and every schema are written again after the last batch
    private boolean readTail(ContainerReader file, StoredRecord index) throws IOException {
        try {
            batches.addAll(BatchIndex.read(index.body()));
        } catch (RuntimeException damaged) {
            return false;
        }
        long tail = file.firstRecord();
        if (!batches.isEmpty()) {
            Optional<StoredRecord> last = file.at(batches.getLast().start(), RecordKind.BATCH);
            if (last.isEmpty()) {
                return false;
            }
            tail = last.get().end();
        }
        read(file, tail);
        return header != null && damagedAt.isEmpty();
    }

    private void read(ContainerReader file, long from) throws IOException {
        long at = from;
        lastRecordEnd = at;
        long size = file.size();
        for (int count = 0; at < size; count++) {
            if (count == MAX_RECORDS) {
                throw new IOException("More than " + MAX_RECORDS + " records");
            }
            Optional<StoredRecord> record = file.at(at);
            if (record.isEmpty()) {
                record = file.next(at + 1);
                if (record.isEmpty()) {
                    break;
                }
                damagedAt.add(at);
            }
            add(record.get());
            at = record.get().end();
            lastRecordEnd = at;
        }
        // a file with no end was cut off there, which is no damage
        if (at < size && end != null) {
            damagedAt.add(at);
        }
    }

    private void add(StoredRecord record) {
        try {
            switch (record.kind()) {
                case RecordKind.HEADER -> header(FileEntries.header(EntriesBody.read(record.body(), deflate)));
                case RecordKind.SCHEMAS -> schemas(record.body());
                case RecordKind.BATCH -> batches.add(new IndexedBatch(record.start(), Batch.header(record)));
                case RecordKind.SUMMARY -> end = FileEntries.end(EntriesBody.read(record.body(), deflate));
                default -> {}
            }
        } catch (RuntimeException damaged) {
            damagedAt.add(record.start());
        }
    }

    private void header(FileRecord.Header read) {
        clock = FileClock.of(read.entries());
        header = header != null ? header : read;
    }

    private void schemas(byte[] body) {
        ByteReader in = new ByteReader(body);
        int first = in.count(Schema.MAX_SCHEMAS, "schemas");
        int count = in.count(Schema.MAX_SCHEMAS - first, "schemas");
        for (int index = 0; index < count; index++) {
            schemas.put(first + index, Schema.read(in.part(in.varLong())));
        }
        schemaBodies.add(body);
    }
}
