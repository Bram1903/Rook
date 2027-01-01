/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert.event;

import ac.rook.api.limit.RookLimit;
import ac.rook.api.limit.RookLimitAction;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a connection alert is shown: a connection limit was applied to a player. It does not mean the player is
 * cheating.
 *
 * <p>To cancel the limit itself, use {@link ac.rook.api.limit.event.RookLimitEvent}.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookConnectionAlertEvent extends RookAlertEvent {

    /**
     * Returns the limit.
     *
     * @return the limit
     * @since 1.0.0
     */
    RookLimit limit();

    /**
     * Returns the name of the limit in the alert.
     *
     * @return the name, such as {@code Lag Spike}
     * @since 1.0.0
     */
    String limitName();

    /**
     * Returns what the limit did to the player.
     *
     * @return the action
     * @since 1.0.0
     */
    RookLimitAction action();

    /**
     * Returns the name of the action in the alert.
     *
     * @return the name, such as {@code Hit cancelled}
     * @since 1.0.0
     */
    String actionName();

    /**
     * Returns how far the player exceeded the limit. If several alerts are combined, this is the last one.
     *
     * @return the details, such as {@code no response for 380 ms}
     * @since 1.0.0
     */
    String details();
}
