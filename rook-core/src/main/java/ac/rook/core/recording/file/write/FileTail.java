/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.write;

import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.file.FileEntries;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.batch.BatchIndex;
import ac.rook.core.recording.file.codec.DeflateCodec;
import ac.rook.core.recording.file.container.ContainerWriter;
import ac.rook.core.recording.file.container.record.EntriesBody;
import ac.rook.core.recording.file.container.record.Footer;
import ac.rook.core.recording.file.container.record.RecordKind;

import java.io.IOException;
import java.util.List;

// what closes a file. The header and the schemas are written again, for a file whose first ones get damaged
record FileTail(ByteWriter header, List<ByteWriter> schemas, BatchIndex index) {

    public void write(ContainerWriter out, FileRecord.End end, DeflateCodec deflate) throws IOException {
        out.record(RecordKind.HEADER, header);
        for (ByteWriter body : schemas) {
            out.record(RecordKind.SCHEMAS, body);
        }
        long indexed = out.record(RecordKind.INDEX, index.body());
        long summary = out.record(RecordKind.SUMMARY, EntriesBody.write(FileEntries.of(end), deflate));
        out.record(RecordKind.END, new Footer(indexed, summary).body());
    }
}
