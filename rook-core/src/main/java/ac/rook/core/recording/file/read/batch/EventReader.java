/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.read.batch;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.event.EventCodec;
import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.file.FileClock;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.batch.BatchHeader;
import ac.rook.core.recording.file.batch.BatchLayout;
import ac.rook.core.recording.file.batch.IndexedBatch;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.container.ContainerReader;
import ac.rook.core.recording.file.container.record.StoredRecord;
import ac.rook.core.recording.file.read.FileScan;
import ac.rook.core.recording.file.schema.Schema;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public final class EventReader {

    private final ContainerReader file;
    private final FileScan scan;
    private final Codecs codecs;
    private final FileClock clock;
    private final Payloads payloads;
    private DecompressionLimit decompressionLimit;

    public EventReader(ContainerReader file, FileScan scan, Codecs codecs, long maxPayloadBytes) throws IOException {
        this.file = file;
        this.scan = scan;
        this.codecs = codecs;
        this.clock = scan.clock();
        this.payloads = new Payloads(scan.batches(), this::batch, maxPayloadBytes);
        this.decompressionLimit = new DecompressionLimit(file.size());
    }

    public void renewLimit() throws IOException {
        decompressionLimit = new DecompressionLimit(file.size());
    }

    public boolean read(IndexedBatch indexed, List<FileRecord> records) throws IOException {
        try {
            Batch batch = batch(indexed.start());
            return batch != null && read(batch, records);
        } catch (RuntimeException damaged) {
            return false;
        }
    }

    private boolean read(Batch batch, List<FileRecord> records) throws IOException {
        int readBytes = 0;
        boolean whole = true;
        while (batch.next()) {
            byte[] values = values(batch);
            if (values == null) {
                whole = false;
                continue;
            }
            readBytes = Math.addExact(readBytes, values.length);
            if (readBytes > BatchHeader.MAX_RAW_BYTES) {
                throw new IllegalStateException(
                        "A batch decompresses to more than " + BatchHeader.MAX_RAW_BYTES + " bytes");
            }
            decompressionLimit.take(values.length);
            FileRecord record = record(batch, values);
            if (record != null) {
                records.add(record);
            }
        }
        return whole;
    }

    private @Nullable Batch batch(long start) throws IOException {
        Optional<StoredRecord> record = file.at(start);
        if (record.isEmpty()) {
            return null;
        }
        decompressionLimit.take(Batch.rawLength(record.get()));
        return Batch.read(record.get(), codecs, scan.schemas());
    }

    private byte @Nullable [] values(Batch batch) throws IOException {
        ByteReader values = batch.values();
        if (values == null) {
            return payloads.get(batch.payload());
        }
        byte[] bytes = values.bytes(values.left());
        if (bytes.length >= BatchLayout.MIN_PAYLOAD_BYTES) {
            payloads.add(batch.payload(), bytes);
        }
        return bytes;
    }

    private @Nullable FileRecord record(Batch batch, byte[] values) {
        long nanos = clock.nanos(batch.time());
        return switch (batch.schema()) {
            case Schema.Packet packet -> packet(packet, nanos, batch.serial(), values);
            case Schema.Event event ->
                event(new FileRecord.Event(
                        nanos, event.name(), EventCodec.read(event.fields(), nanos, new ByteReader(values))));
            case Schema.Unknown _ -> null;
        };
    }

    private static FileRecord packet(Schema.Packet packet, long nanos, long serial, byte[] values) {
        byte[] bytes = values;
        if (packet.id() != Schema.Packet.NO_ID) {
            ByteWriter whole = new ByteWriter(new byte[ByteWriter.varLongSize(packet.id()) + values.length]);
            whole.varLong(packet.id());
            whole.bytes(values);
            bytes = whole.array();
        }
        Schema.Description description = packet.description();
        return new FileRecord.Packet(
                nanos, packet.name(), description.flags(), description.phase(), serial, description.origin(), bytes);
    }

    private static FileRecord event(FileRecord.Event event) {
        long nanos = event.nanos();
        EventFields fields = event.fields();
        if (event.is(FileRecord.ServerTick.TYPE)) {
            return new FileRecord.ServerTick(nanos, fields.bool("end"));
        }
        if (event.is(FileRecord.Note.TYPE)) {
            return new FileRecord.Note(nanos, fields.entries("entries"));
        }
        return event;
    }
}
