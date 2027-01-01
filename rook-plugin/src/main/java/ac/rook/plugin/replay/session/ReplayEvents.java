/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.session;

import ac.rook.api.user.RookUser;
import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.recording.RecordingEntries;
import ac.rook.plugin.api.replay.ActiveReplays;
import ac.rook.plugin.api.replay.PaperReplay;
import ac.rook.plugin.api.replay.event.PaperReplayEntryEvent;
import ac.rook.plugin.api.replay.event.PaperReplayLeaveEvent;
import ac.rook.plugin.api.replay.event.PaperReplayStartEvent;

import java.time.Duration;
import java.util.Optional;

final class ReplayEvents {

    private final EventListeners<PaperReplayStartEvent> starts;
    private final EventListeners<PaperReplayEntryEvent> entries;
    private final EventListeners<PaperReplayLeaveEvent> leaves;
    private final ActiveReplays replays;

    ReplayEvents(PaperRookEvents events, ActiveReplays replays) {
        this.starts = events.listeners(PaperReplayStartEvent.class);
        this.entries = events.listeners(PaperReplayEntryEvent.class);
        this.leaves = events.listeners(PaperReplayLeaveEvent.class);
        this.replays = replays;
    }

    // the plugin that did not let them, or empty where they are in it from now on
    Optional<String> enter(RookUser user, PaperReplay replay) {
        Optional<String> cancelledBy =
                starts.empty() ? Optional.empty() : starts.cancelledBy(new PaperReplayStartEvent(user, replay));
        if (cancelledBy.isEmpty()) {
            replays.entered(user, replay);
        }
        return cancelledBy;
    }

    void reached(RookUser user, PaperReplay replay, RecordedAlert.Entry reached) {
        if (!entries.empty()) {
            entries.call(new PaperReplayEntryEvent(
                    user,
                    replay,
                    reached.entry().plugin(),
                    RecordingEntries.of(reached.entry()),
                    Duration.ofNanos(reached.nanos())));
        }
    }

    void left(RookUser user, PaperReplay replay) {
        replays.left(user, replay);
        if (!leaves.empty()) {
            leaves.call(new PaperReplayLeaveEvent(user, replay));
        }
    }
}
