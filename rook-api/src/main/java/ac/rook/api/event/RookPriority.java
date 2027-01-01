/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.event;

/**
 * The priority of a listener, from first to last. Names and order are the same as in Bukkit.
 *
 * <p>Listeners with the same priority are called in the order they were registered. Later releases may add constants,
 * so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
public enum RookPriority {

    /**
     * Called first. Every other listener can overrule it.
     *
     * @since 1.0.0
     */
    LOWEST,

    /**
     * Called early.
     *
     * @since 1.0.0
     */
    LOW,

    /**
     * The default.
     *
     * @since 1.0.0
     */
    NORMAL,

    /**
     * Called late.
     *
     * @since 1.0.0
     */
    HIGH,

    /**
     * Called last of the listeners that can cancel the event.
     *
     * @since 1.0.0
     */
    HIGHEST,

    /**
     * Called after all others, to see the outcome. It cannot cancel the event.
     *
     * @since 1.0.0
     */
    MONITOR
}
