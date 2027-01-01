/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.placeholder;

import ac.rook.api.user.RookUser;

/**
 * A {@code %rk_name%} placeholder added by a plugin.
 *
 * @since 1.0.0
 */
@FunctionalInterface
public interface RookPlaceholder {

    /**
     * Returns the value for a player. It can be called on any thread, including the server thread.
     *
     * <p>Never block or access the world here. If it throws, the exception is logged and the value is empty.
     *
     * @param user the player
     * @return the value as plain text
     * @since 1.0.0
     */
    String value(RookUser user);
}
