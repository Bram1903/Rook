/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording.event;

import ac.rook.api.recording.event.RookRecordingDeleteEvent;
import ac.rook.api.recording.store.RookStoredRecording;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.event.PaperUserEvent;
import lombok.Getter;

import java.nio.file.Path;

@Getter
public final class PaperRecordingDeleteEvent extends PaperUserEvent implements RookRecordingDeleteEvent {

    private final Path file;
    private final RookStoredRecording recording;

    public PaperRecordingDeleteEvent(RookUser user, Path file, RookStoredRecording recording) {
        super(user);
        this.file = file;
        this.recording = recording;
    }

    @Override
    public boolean mayBlock() {
        return true;
    }
}
