/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.user.event;

import ac.rook.api.user.RookDisconnectReason;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised when Rook disconnects a player. Kicks by a punishment are a
 * {@link ac.rook.api.punishment.event.RookPunishmentEvent} instead.
 *
 * <p>Raised once per connection, before the {@link RookQuitEvent}. To prevent a disconnect, cancel the
 * {@link ac.rook.api.limit.event.RookLimitEvent} or {@link RookModEvent} that comes before it.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookDisconnectEvent extends RookUserEvent {

    /**
     * Returns why Rook disconnects the player.
     *
     * @return the reason
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    RookDisconnectReason reason();

    /**
     * Returns the details, as shown in the console.
     *
     * @return the details, such as {@code pong -65614 received before a teleport was accepted}
     * @since 1.0.0
     */
    String details();
}
