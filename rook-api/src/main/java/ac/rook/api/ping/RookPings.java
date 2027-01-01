/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.ping;

import ac.rook.api.RookRegistration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

/**
 * The ids of the pings Rook sends, for plugins that send their own pings.
 *
 * <p>Safe from any thread. Rook picks a random range on every start. A change only applies to players who join later.
 *
 * {@snippet :
 * rook.pings().reserve(plugin, -20_000, -10_000);
 * }
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookPings {

    /**
     * Returns the lowest id Rook sends.
     *
     * @return the lowest id
     * @since 1.0.0
     */
    int minId();

    /**
     * Returns the highest id Rook sends.
     *
     * @return the highest id
     * @since 1.0.0
     */
    int maxId();

    /**
     * Reserves a range of ids that Rook will not use. Call it in {@code onEnable}, because players who are already
     * online keep their ids.
     *
     * @param plugin the plugin that sends these ids
     * @param minId the lowest id of the range
     * @param maxId the highest id of the range
     * @return the registration
     * @throws IllegalArgumentException if {@code minId} is above {@code maxId} or no ids are left for Rook
     * @throws IllegalStateException if the plugin is not enabled
     * @since 1.0.0
     */
    RookRegistration reserve(Plugin plugin, int minId, int maxId);
}
