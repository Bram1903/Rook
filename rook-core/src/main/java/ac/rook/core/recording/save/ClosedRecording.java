/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.save;

import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.request.RecordingRequest;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.UUID;

public record ClosedRecording(
        Path path,
        UUID uniqueId,
        String player,
        @Nullable RecordingRequest request,
        @Nullable SaveReason reason) {

    public boolean saved() {
        return request != null || reason != null;
    }

    public String word() {
        if (request != null) {
            return request.label().word();
        }
        return reason != null ? reason.word() : RecordingLabel.UNKNOWN.word();
    }
}
