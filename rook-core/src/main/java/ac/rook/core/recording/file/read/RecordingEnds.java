/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.read;

import ac.rook.core.recording.file.FileRecord;

import java.util.Optional;

public record RecordingEnds(Optional<FileRecord.Header> header, Optional<FileRecord.End> end) {

    public static final RecordingEnds NONE = new RecordingEnds(Optional.empty(), Optional.empty());
}
