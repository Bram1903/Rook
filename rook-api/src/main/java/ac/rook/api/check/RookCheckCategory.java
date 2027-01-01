/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.check;

/**
 * The category of a check.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
public enum RookCheckCategory {
    /**
     * Breaking and placing blocks, such as the speed and the reach.
     *
     * @since 1.0.0
     */
    BLOCK,

    /**
     * Attacks, such as the reach and the hitbox.
     *
     * @since 1.0.0
     */
    COMBAT,

    /**
     * Abuse of the connection in combat, such as backtrack and fake lag. A bad connection can look the same, so these
     * checks can be turned off with {@code checks.backtrack-and-fake-lag}.
     *
     * @since 1.0.0
     */
    CONNECTION,

    /**
     * Inventory actions, and actions while an inventory is open.
     *
     * @since 1.0.0
     */
    INVENTORY,

    /**
     * Movement, compared with every movement possible in vanilla.
     *
     * @since 1.0.0
     */
    MOVEMENT,

    /**
     * The order and the values of packets, except those of the inventory.
     *
     * @since 1.0.0
     */
    PACKET,

    /**
     * The tick rate of the client, which timer cheats change.
     *
     * @since 1.0.0
     */
    TIMER
}
