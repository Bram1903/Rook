/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.user.event;

import ac.rook.api.event.RookEvent;
import ac.rook.api.user.RookUser;
import org.jetbrains.annotations.ApiStatus;

/**
 * An event about a player. It is raised on the player's connection thread unless the event says otherwise.
 *
 * <p>Listen to this type to receive every event about players.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookUserEvent extends RookEvent {

    /**
     * Returns the player.
     *
     * @return the user, who may be offline
     * @since 1.0.0
     */
    RookUser user();
}
