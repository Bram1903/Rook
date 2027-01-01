/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording.event;

import ac.rook.api.recording.event.RookRecordingStartEvent;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.event.PaperUserEvent;
import lombok.Getter;

@Getter
public final class PaperRecordingStartEvent extends PaperUserEvent implements RookRecordingStartEvent {

    private final boolean automatic;

    public PaperRecordingStartEvent(RookUser user, boolean automatic) {
        super(user);
        this.automatic = automatic;
    }
}
