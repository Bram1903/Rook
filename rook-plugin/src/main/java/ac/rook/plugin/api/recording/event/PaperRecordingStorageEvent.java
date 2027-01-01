/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording.event;

import ac.rook.api.recording.event.RookRecordingStorageEvent;
import ac.rook.api.recording.store.RookStorageStatus;
import ac.rook.plugin.api.event.PaperEvent;
import lombok.Getter;

@Getter
public final class PaperRecordingStorageEvent extends PaperEvent implements RookRecordingStorageEvent {

    private final RookStorageStatus status;
    private final String cause;

    public PaperRecordingStorageEvent(RookStorageStatus status, String cause) {
        this.status = status;
        this.cause = cause;
    }
}
