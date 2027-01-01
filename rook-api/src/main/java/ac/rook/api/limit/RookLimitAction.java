/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.limit;

import org.jetbrains.annotations.ApiStatus;

/**
 * The action of a connection limit.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public enum RookLimitAction {
    /**
     * A hit is cancelled.
     *
     * @since 1.0.0
     */
    ATTACK,
    /**
     * An interaction with an entity is cancelled.
     *
     * @since 1.0.0
     */
    INTERACT,
    /**
     * The use of an item is cancelled.
     *
     * @since 1.0.0
     */
    ITEM_USE,
    /**
     * A click in an inventory is cancelled.
     *
     * @since 1.0.0
     */
    INVENTORY_CLICK,
    /**
     * A block break is cancelled.
     *
     * @since 1.0.0
     */
    BLOCK_BREAK,
    /**
     * The use of an item on a block is cancelled, including placing a block.
     *
     * @since 1.0.0
     */
    BLOCK_PLACE,
    /**
     * The player is set back.
     *
     * @since 1.0.0
     */
    SETBACK,
    /**
     * Packets to the player are held back until the client responds.
     *
     * @since 1.0.0
     */
    PAUSE,
    /**
     * The player is disconnected. Not used in {@link ac.rook.api.limit.event.RookLimitEvent}.
     *
     * @since 1.0.0
     */
    DISCONNECT
}
