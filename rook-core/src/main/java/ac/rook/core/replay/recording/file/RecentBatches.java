/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.file;

import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.read.RecordingFile;

import java.io.IOException;
import java.util.List;

// the last two batches, since a cursor also reads the record after its own
final class RecentBatches {

    private static final int NONE = -1;

    private final RecordingFile file;
    private int newest = NONE;
    private List<FileRecord> newestRecords = List.of();
    private int previous = NONE;
    private List<FileRecord> previousRecords = List.of();

    RecentBatches(RecordingFile file) {
        this.file = file;
    }

    boolean has(int batch) {
        return batch < file.batches();
    }

    List<FileRecord> records(int batch) throws IOException {
        if (batch == newest) {
            return newestRecords;
        }
        if (batch == previous) {
            return previousRecords;
        }
        List<FileRecord> records = file.records(batch);
        previous = newest;
        previousRecords = newestRecords;
        newest = batch;
        newestRecords = records;
        return records;
    }
}
