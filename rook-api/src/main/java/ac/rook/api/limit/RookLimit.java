/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.limit;

import org.jetbrains.annotations.ApiStatus;

/**
 * A connection limit. It stops actions that are unfair to other players, such as a hit on a target that moved away long
 * ago. It applies to everyone and does not mean the player is cheating.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public enum RookLimit {
    /**
     * The client did not respond to a ping or end a tick for 3 seconds. Hits are cancelled and the player is set back.
     *
     * @since 1.0.0
     */
    LAG_SPIKE,
    /**
     * The player hit a position the target left longer ago than lag compensation allows. The hit is cancelled.
     *
     * @since 1.0.0
     */
    LAG_COMPENSATION,
    /**
     * The target of a hit is out of reach on the server by more than {@code connection.max-extra-reach}. The hit is
     * cancelled.
     *
     * @since 1.0.0
     */
    SERVER_REACH,
    /**
     * The player hit through a block that the server already placed, but their client does not have yet. The hit is
     * cancelled.
     *
     * @since 1.0.0
     */
    WALL_HIT,
    /**
     * The player placed a block against a ghost block. The placement is cancelled.
     *
     * @since 1.0.0
     */
    GHOST_PLACEMENT,
    /**
     * The player used or stood on a ghost block, or walked through a block that is only gone on their client. They are
     * set back and their clicks are cancelled.
     *
     * @since 1.0.0
     */
    GHOST_BLOCK,
    /**
     * The player used an item while the server changed their selected slot. The use is cancelled, because the server
     * would use the item in the new slot.
     *
     * @since 1.0.0
     */
    SLOT_DESYNC,
    /**
     * The player started gliding with an elytra the server does not have. They are set back.
     *
     * @since 1.0.0
     */
    GLIDE_DESYNC,
    /**
     * The player delayed knockback for longer than their latency allows, or combined the knockback of two hits. They
     * are set back.
     *
     * @since 1.0.0
     */
    DELAYED_KNOCKBACK,
    /**
     * The player was pushed by entities while the world was loading, and moved further than the knockback of a hit.
     * They are set back.
     *
     * @since 1.0.0
     */
    LOADING_PUSH,
    /**
     * The player moved in or clicked on a chunk the server has not sent yet, such as with a mod that caches chunks.
     * They are set back and their clicks are cancelled until the chunk is sent.
     *
     * @since 1.0.0
     */
    UNLOADED_CHUNK,
    /**
     * The player delayed a movement update, such as an effect, a speed or a game mode, for longer than their latency
     * allows while still moving. They are set back.
     *
     * @since 1.0.0
     */
    DELAYED_UPDATE,
    /**
     * The client sent nothing for a while and then many ticks at once. Above {@code connection.max-blink-ticks}, hits,
     * uses and placements are cancelled. A player who moved too far is set back to where it started.
     *
     * @since 1.0.0
     */
    BLINK,
    /**
     * The client did not respond to a ping for longer than its latency allows. No packets are sent to it until it
     * responds.
     *
     * @since 1.0.0
     */
    PAUSED_CONNECTION,
    /**
     * The player clicked faster than {@code clicks} in {@code config.yml} allows. Raised at most once per tick for each
     * mouse button.
     *
     * @since 1.0.0
     */
    CLICKS,
    /**
     * The client did not respond to a ping or end a tick within {@code connection.timeout-seconds}, and is
     * disconnected. If it keeps playing without responding to pings, {@code connection.pong-timeout-seconds} applies
     * instead.
     *
     * @since 1.0.0
     */
    RESPONSE_TIMEOUT,
    /**
     * The client sent a pong or accepted a teleport out of order, which a slow connection cannot cause. It is
     * disconnected.
     *
     * @since 1.0.0
     */
    OUT_OF_ORDER,
    /**
     * The player got more than {@code checks.max-flags} flags within 10 seconds. They are disconnected.
     *
     * @since 1.0.0
     */
    FLAGS,
    /**
     * Rook cancelled more than 3,500 packets of the player within 7 seconds. They are disconnected.
     *
     * @since 1.0.0
     */
    CANCELLED_PACKETS,
    /**
     * Rook failed to handle a packet and can no longer check the player. They are disconnected, and the error is
     * logged.
     *
     * @since 1.0.0
     */
    UNHANDLED_PACKET
}
