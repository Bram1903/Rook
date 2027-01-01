/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording.event;

import ac.rook.api.recording.event.RookRecordingStoredEvent;
import ac.rook.api.recording.store.RookStoredRecording;
import ac.rook.plugin.api.event.PaperEvent;
import lombok.Getter;

@Getter
public final class PaperRecordingStoredEvent extends PaperEvent implements RookRecordingStoredEvent {

    private final RookStoredRecording recording;

    public PaperRecordingStoredEvent(RookStoredRecording recording) {
        this.recording = recording;
    }
}
