/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.exemption;

import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

/**
 * An exemption of a player.
 *
 * <p>Safe from any thread. It ends when its duration is over, {@link #end(Plugin)} is called, its plugin is disabled or
 * the player leaves.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookExemption {

    /**
     * Returns which checks or limits it covers.
     *
     * @return the scope
     * @since 1.0.0
     */
    RookExemptionScope scope();

    /**
     * Returns what the player is exempt from.
     *
     * @return an immutable set, never empty
     * @since 1.0.0
     */
    Set<RookExemptionType> types();

    /**
     * Returns the plugin that exempted the player.
     *
     * @return the plugin
     * @since 1.0.0
     */
    Plugin plugin();

    /**
     * Returns why the player is exempt.
     *
     * @return the reason, empty for none
     * @since 1.0.0
     */
    String reason();

    /**
     * Returns the remaining time.
     *
     * @return the remaining time, zero if it ended, empty if it has no duration
     * @since 1.0.0
     */
    Optional<Duration> remaining();

    /**
     * Returns whether it is active or about to start.
     *
     * @return {@code false} once it ended
     * @since 1.0.0
     */
    boolean active();

    /**
     * Ends the exemption. Any plugin can do this, not only the one that started it. Does nothing if it already ended.
     *
     * <p>Returns immediately. The exemption ends on the player's connection thread, before their next packet.
     *
     * @param plugin the plugin that ends it, stored in the player's recording
     * @return {@code false} if it already ended
     * @since 1.0.0
     */
    boolean end(Plugin plugin);
}
