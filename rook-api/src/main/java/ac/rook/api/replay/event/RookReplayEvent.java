/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.replay.event;

import ac.rook.api.replay.RookReplay;
import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * An event about a player who watches a replay. {@link #user()} is the viewer.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookReplayEvent extends RookUserEvent {

    /**
     * Returns the replay.
     *
     * @return the replay
     * @since 1.0.0
     */
    RookReplay replay();
}
