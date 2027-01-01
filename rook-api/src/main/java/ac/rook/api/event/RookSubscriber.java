/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.event;

import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

/**
 * A registered listener, see {@link RookEvents#subscribers(Class)}.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookSubscriber {

    /**
     * Returns the plugin the listener belongs to.
     *
     * @return the plugin
     * @since 1.0.0
     */
    Plugin plugin();

    /**
     * Returns the priority of the listener.
     *
     * @return the priority
     * @since 1.0.0
     */
    RookPriority priority();

    /**
     * Returns whether the listener is async.
     *
     * @return {@code true} if it is async
     * @since 1.0.0
     */
    boolean async();
}
