/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.replay.event;

import org.jetbrains.annotations.ApiStatus;

/**
 * Raised after a player left a replay.
 *
 * <p>Raised once for every {@link RookReplayStartEvent} that was not cancelled, even if the player never joined the
 * replay or left the server. Raised on the player's connection thread, or on the thread of the start event if the
 * connection was already closed.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookReplayLeaveEvent extends RookReplayEvent {}
