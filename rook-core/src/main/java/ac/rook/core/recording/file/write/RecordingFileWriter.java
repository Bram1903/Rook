/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.write;

import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.file.FileClock;
import ac.rook.core.recording.file.FileEntries;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.PacketNames;
import ac.rook.core.recording.file.batch.BatchHeader;
import ac.rook.core.recording.file.batch.BatchIndex;
import ac.rook.core.recording.file.container.ContainerWriter;
import ac.rook.core.recording.file.container.record.EntriesBody;
import ac.rook.core.recording.file.container.record.RecordKind;
import ac.rook.core.recording.file.write.batch.BatchWriter;
import ac.rook.core.recording.file.write.batch.FileState;
import ac.rook.core.recording.row.Rows;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

public final class RecordingFileWriter implements AutoCloseable {

    private final ContainerWriter out;
    private final BatchWriter batches;
    private final ByteWriter header;
    private final FileState state;
    private final BatchIndex index = new BatchIndex();

    private RecordingFileWriter(ContainerWriter out, BatchWriter batches, ByteWriter header, FileState state) {
        this.out = out;
        this.batches = batches;
        this.header = header;
        this.state = state;
    }

    public static RecordingFileWriter start(
            OutputStream out, FileRecord.Header header, PacketNames names, BatchWriter batches) throws IOException {
        ContainerWriter container = ContainerWriter.start(out);
        ByteWriter body = EntriesBody.write(FileEntries.of(header), batches.deflate());
        container.record(RecordKind.HEADER, body);
        FileState state = new FileState(FileClock.of(header.entries()), names);
        return new RecordingFileWriter(container, batches, body, state);
    }

    public long written() {
        return out.written();
    }

    public void write(Rows rows) throws IOException {
        BatchHeader header = batches.write(rows, state);
        if (state.schemas().hasNew()) {
            out.record(RecordKind.SCHEMAS, state.schemas().takeNew());
        }
        index.add(out.record(RecordKind.BATCH, batches.body()), header);
        state.addEvents(header.events());
    }

    public void end(FileRecord.End end) throws IOException {
        new FileTail(header, List.of(state.schemas().all()), index).write(out, end, batches.deflate());
    }

    @Override
    public void close() throws IOException {
        out.close();
    }
}
