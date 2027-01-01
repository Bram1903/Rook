/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.entry;

import ac.rook.core.config.message.command.replay.BusyState;
import ac.rook.core.recording.session.Recordings;
import ac.rook.protocol.user.ProtocolUser;

import java.util.Optional;

public final class EntryRules {

    private final Recordings recordings;

    public EntryRules(Recordings recordings) {
        this.recordings = recordings;
    }

    // on the player's thread
    public Optional<BusyState> denial(Watcher watcher) {
        if (recorded(watcher.user())) {
            return Optional.of(BusyState.RECORDED);
        }
        return watcher.player().isDead() ? Optional.of(BusyState.DEAD) : Optional.empty();
    }

    // a replay ends the recording, and somebody requested this one
    private boolean recorded(ProtocolUser user) {
        return recordings
                .openOf(user)
                .filter(session -> session.reasons().manual())
                .isPresent();
    }
}
