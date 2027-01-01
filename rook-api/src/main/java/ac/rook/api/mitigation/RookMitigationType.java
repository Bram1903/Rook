/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.mitigation;

import org.jetbrains.annotations.ApiStatus;

/**
 * The type of a mitigation.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public enum RookMitigationType {
    /**
     * The player's attacks are cancelled before the server handles them.
     *
     * @since 1.0.0
     */
    ATTACK(true),
    /**
     * The player deals less damage.
     *
     * @since 1.0.0
     */
    ATTACK_DAMAGE(true),
    /**
     * The player has less reach. Attacks on a target further away are cancelled. Only used by checks.
     *
     * @since 1.0.0
     */
    ATTACK_REACH(false),
    /**
     * The player takes more damage from other players and their end crystals. The damage is divided by the factor, so
     * {@code 0.8} is 25% more.
     *
     * @since 1.0.0
     */
    DEFENSE(true),
    /**
     * The player's shield is disabled for five seconds when it blocks an attack of another player, like an axe does.
     *
     * @since 1.0.0
     */
    SHIELD(true),
    /**
     * The player's interactions with entities are cancelled.
     *
     * @since 1.0.0
     */
    INTERACT(true),
    /**
     * The player stops using their item and cannot use another one, such as food, a bow, a shield or an ender pearl.
     *
     * @since 1.0.0
     */
    ITEM_USE(true),
    /**
     * The player's hotbar slot changes are cancelled, and the slot of the server is sent again.
     *
     * @since 1.0.0
     */
    SLOT(true),
    /**
     * The player's clicks, drags, trades, drops and hand swaps are cancelled, and the inventory is sent again. An open
     * container, such as a chest, is closed.
     *
     * @since 1.0.0
     */
    INVENTORY_CLICK(true),
    /**
     * The player's block breaks are cancelled, and the block is sent again.
     *
     * @since 1.0.0
     */
    BLOCK_BREAK(true),
    /**
     * The player's uses of an item on a block are cancelled, including placing a block. The blocks are sent again.
     *
     * @since 1.0.0
     */
    BLOCK_PLACE(true),
    /**
     * The player cannot start sprinting on the server, so their hits do not count as sprint hits.
     *
     * @since 1.0.0
     */
    SPRINT(true),
    /**
     * The player cannot start gliding.
     *
     * @since 1.0.0
     */
    GLIDE(true),
    /**
     * The player is dismounted and cannot mount anything, not even by another plugin.
     *
     * @since 1.0.0
     */
    RIDE(true),
    /**
     * The player does not regenerate health from a full hunger bar or on peaceful difficulty.
     *
     * @since 1.0.0
     */
    REGENERATION(true),
    /**
     * The player is teleported back to their last valid position and keeps their rotation. Knockback they ignored is
     * applied.
     *
     * @since 1.0.0
     */
    SETBACK(true),
    /**
     * A flagged movement is cancelled before the server handles it. Only used by checks.
     *
     * @since 1.0.0
     */
    MOVE(false),
    /**
     * A spoofed onGround state is corrected, so the player takes fall damage. Only used by checks.
     *
     * @since 1.0.0
     */
    GROUND(false),
    /**
     * All actions of a tick are cancelled, because the client runs too fast. Only used by checks.
     *
     * @since 1.0.0
     */
    TICK(false),
    /**
     * A packet that a vanilla client does not send is cancelled. Only used by checks.
     *
     * @since 1.0.0
     */
    PACKET(false);

    private final boolean requestable;

    RookMitigationType(boolean requestable) {
        this.requestable = requestable;
    }

    /**
     * Returns whether a plugin can use it in a {@link RookMitigationRequest}.
     *
     * @return {@code true} if a plugin can request it
     * @since 1.0.0
     */
    public boolean requestable() {
        return requestable;
    }
}
