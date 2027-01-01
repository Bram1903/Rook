/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.replay.event;

import ac.rook.api.replay.RookReplay;
import ac.rook.api.replay.event.RookReplayStartEvent;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.event.PaperUserEvent;
import lombok.Getter;

@Getter
public final class PaperReplayStartEvent extends PaperUserEvent implements RookReplayStartEvent {

    private final RookReplay replay;

    public PaperReplayStartEvent(RookUser user, RookReplay replay) {
        super(user);
        this.replay = replay;
    }
}
