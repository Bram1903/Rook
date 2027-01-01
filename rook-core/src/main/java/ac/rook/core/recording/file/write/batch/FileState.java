/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.write.batch;

import ac.rook.core.recording.file.FileClock;
import ac.rook.core.recording.file.PacketNames;
import ac.rook.core.recording.file.schema.SchemaTable;
import lombok.Getter;

@Getter
public final class FileState {

    private final FileClock clock;
    private final SchemaTable schemas;
    private final PayloadTable payloads = new PayloadTable();
    private final ColumnEncodings encodings = new ColumnEncodings();
    private long events;

    public FileState(FileClock clock, PacketNames names) {
        this.clock = clock;
        this.schemas = new SchemaTable(names);
    }

    public void addEvents(int written) {
        events += written;
    }
}
