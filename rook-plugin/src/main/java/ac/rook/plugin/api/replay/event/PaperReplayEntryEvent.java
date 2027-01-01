/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.replay.event;

import ac.rook.api.recording.entry.RookRecordingEntry;
import ac.rook.api.replay.RookReplay;
import ac.rook.api.replay.event.RookReplayEntryEvent;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.event.PaperUserEvent;
import lombok.Getter;

import java.time.Duration;

@Getter
public final class PaperReplayEntryEvent extends PaperUserEvent implements RookReplayEntryEvent {

    private final RookReplay replay;
    private final String plugin;
    private final RookRecordingEntry entry;
    private final Duration time;

    public PaperReplayEntryEvent(
            RookUser user, RookReplay replay, String plugin, RookRecordingEntry entry, Duration time) {
        super(user);
        this.replay = replay;
        this.plugin = plugin;
        this.entry = entry;
        this.time = time;
    }
}
