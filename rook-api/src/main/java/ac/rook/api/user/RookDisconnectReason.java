/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.user;

import org.jetbrains.annotations.ApiStatus;

/**
 * The reason Rook disconnects a player.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public enum RookDisconnectReason {
    /**
     * The client did not respond for longer than {@code connection} in {@code config.yml} allows.
     *
     * @since 1.0.0
     */
    RESPONSE_TIMEOUT,
    /**
     * The client sent a pong or accepted a teleport out of order, which a slow connection cannot cause. See
     * {@code connection.disconnect-out-of-order} in {@code config.yml}.
     *
     * @since 1.0.0
     */
    OUT_OF_ORDER,
    /**
     * The player got more than {@code checks.max-flags} flags within 10 seconds.
     *
     * @since 1.0.0
     */
    FLAGS,
    /**
     * Rook cancelled more than 3,500 packets of the player within 7 seconds.
     *
     * @since 1.0.0
     */
    CANCELLED_PACKETS,
    /**
     * Rook failed to handle a packet and can no longer check the player. The error is logged.
     *
     * @since 1.0.0
     */
    UNHANDLED_PACKET,
    /**
     * The client sent an invalid packet, such as one with a value that is not finite. The connection is closed without
     * a message.
     *
     * @since 1.0.0
     */
    INVALID_PACKET,
    /**
     * The client has a mod that is not allowed in {@code mods.yml}.
     *
     * @since 1.0.0
     */
    MOD
}
