/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.replay.event;

import ac.rook.api.event.RookCancellable;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a player joins a replay. If it is cancelled, the player sees which plugin did it.
 *
 * <p>Raised on the player's server thread. Until the {@link RookReplayLeaveEvent}, the player stays at their location,
 * but is invisible, invulnerable and not checked. Rook does not check whether the player is in combat, so cancel the
 * event if players must not escape a fight this way.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookReplayStartEvent extends RookReplayEvent, RookCancellable {}
