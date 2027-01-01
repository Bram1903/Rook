/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.limit.event;

import ac.rook.api.event.RookCancellable;
import ac.rook.api.limit.RookLimit;
import ac.rook.api.limit.RookLimitAction;
import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a connection limit is applied to a player. Cancelling it allows the action of the player.
 *
 * <p>For a setback it is raised once until the client responds. If a limit that disconnects is cancelled, the player
 * stays connected and the event is raised again a moment later if they still exceed it. A client that sends nothing for
 * five minutes is always disconnected, without this event.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookLimitEvent extends RookUserEvent, RookCancellable {

    /**
     * Returns the limit.
     *
     * @return the limit
     * @since 1.0.0
     */
    RookLimit limit();

    /**
     * Returns the action of the limit.
     *
     * @return the action, such as {@link RookLimitAction#ATTACK} for a hit that is cancelled
     * @since 1.0.0
     */
    RookLimitAction action();

    /**
     * Returns how far the player exceeded the limit, as shown in a connection alert.
     *
     * @return the details, such as {@code no response for 380 ms}
     * @since 1.0.0
     */
    String details();
}
