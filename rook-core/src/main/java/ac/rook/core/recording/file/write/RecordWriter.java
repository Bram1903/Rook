/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.write;

import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.row.BlockPool;
import ac.rook.core.recording.row.Descriptions;
import ac.rook.core.recording.row.RowBlock;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

public final class RecordWriter {

    private static final long MAX_FILL_NANOS = TimeUnit.SECONDS.toNanos(5);

    private final RecordingFileWriter file;
    private final Descriptions descriptions = new Descriptions();

    private RowBlock block = block();

    public RecordWriter(RecordingFileWriter file) {
        this.file = file;
    }

    public void write(FileRecord record) throws IOException {
        if (record instanceof FileRecord.End end) {
            flush();
            file.end(end);
            return;
        }
        boolean due = !block.isEmpty() && record.nanos() - block.firstNanos() >= MAX_FILL_NANOS;
        if (due || !add(record)) {
            flush();
            add(record);
        }
    }

    public void flush() throws IOException {
        if (!block.isEmpty()) {
            file.write(block.rows());
            block = block();
        }
    }

    private boolean add(FileRecord record) {
        long nanos = record.nanos();
        return switch (record) {
            case FileRecord.Packet packet -> add(packet);
            case FileRecord.ServerTick tick -> block.event(nanos, FileRecord.ServerTick.TYPE, tick);
            case FileRecord.Note note -> block.event(nanos, FileRecord.Note.TYPE, note);
            case FileRecord.Event event -> block.event(nanos, type(event), event.fields());
            case FileRecord.Header _, FileRecord.End _ -> true;
        };
    }

    private boolean add(FileRecord.Packet packet) {
        byte[] phase = packet.phase().getBytes(StandardCharsets.UTF_8);
        byte[] origin = packet.origin().getBytes(StandardCharsets.UTF_8);
        byte[] bytes = packet.bytes();
        int at = block.packet(packet.nanos(), packet.flags(), phase, packet.serial(), origin, bytes.length);
        if (at == RowBlock.DOES_NOT_FIT) {
            return false;
        }
        System.arraycopy(bytes, 0, block.bytes(), at, bytes.length);
        return true;
    }

    private static EventType<EventFields> type(FileRecord.Event event) {
        return event.fields().type(event.name());
    }

    private RowBlock block() {
        return new RowBlock(new byte[BlockPool.FULL_BYTES], descriptions);
    }
}
