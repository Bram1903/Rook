/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.read;

import ac.rook.core.recording.file.FileEntries;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.batch.BatchIndex;
import ac.rook.core.recording.file.batch.IndexedBatch;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.codec.DeflateCodec;
import ac.rook.core.recording.file.container.ContainerReader;
import ac.rook.core.recording.file.container.FileBytes;
import ac.rook.core.recording.file.container.record.EntriesBody;
import ac.rook.core.recording.file.container.record.Footer;
import ac.rook.core.recording.file.container.record.RecordKind;
import ac.rook.core.recording.file.container.record.StoredRecord;
import ac.rook.core.recording.file.read.batch.EventReader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.function.Consumer;
import java.util.function.Function;

public final class RecordingReader {

    private static final long MAX_PAYLOAD_BYTES = 64L << 20;

    private final Codecs codecs;
    private final DeflateCodec deflate = new DeflateCodec();

    public RecordingReader(Codecs codecs) {
        this.codecs = codecs;
    }

    public ReadResult read(Path path, Consumer<FileRecord> records) throws IOException {
        try (ContainerReader file = ContainerReader.open(path)) {
            FileScan scan = FileScan.of(file, deflate);
            records.accept(scan.header());
            List<Long> damagedAt = new ArrayList<>(scan.damagedAt());
            EventReader events = new EventReader(file, scan, codecs, MAX_PAYLOAD_BYTES);
            for (IndexedBatch batch : scan.batches()) {
                List<FileRecord> read = new ArrayList<>(batch.header().events());
                if (!events.read(batch, read)) {
                    damagedAt.add(batch.start());
                }
                read.forEach(records);
            }
            FileRecord.End end = scan.end();
            if (end != null) {
                records.accept(end);
            }
            return new ReadResult(damagedAt, end != null);
        }
    }

    public RecordingFile open(Path path) throws IOException {
        return RecordingFile.open(path, codecs, deflate);
    }

    public RecordingEnds ends(Path path) throws IOException {
        return ends(FileBytes.of(path));
    }

    public RecordingEnds ends(FileBytes bytes) throws IOException {
        try (ContainerReader file = ContainerReader.open(bytes)) {
            Optional<Footer> places = file.end();
            return new RecordingEnds(
                    body(file, file.firstRecord(), RecordKind.HEADER, body -> FileEntries.header(entries(body))),
                    places.isEmpty()
                            ? Optional.empty()
                            : body(
                                    file,
                                    places.get().summary(),
                                    RecordKind.SUMMARY,
                                    body -> FileEntries.end(entries(body))));
        }
    }

    public List<IndexedBatch> index(Path path) throws IOException {
        try (ContainerReader file = ContainerReader.open(path)) {
            Optional<Footer> places = file.end();
            if (places.isEmpty()) {
                return List.of();
            }
            return body(file, places.get().index(), RecordKind.INDEX, BatchIndex::read)
                    .orElse(List.of());
        }
    }

    private SequencedMap<String, String> entries(byte[] body) {
        return EntriesBody.read(body, deflate);
    }

    private static <T> Optional<T> body(ContainerReader file, long start, int kind, Function<byte[], T> read)
            throws IOException {
        Optional<StoredRecord> record = file.at(start, kind);
        try {
            return record.map(StoredRecord::body).map(read);
        } catch (RuntimeException damaged) {
            return Optional.empty();
        }
    }
}
