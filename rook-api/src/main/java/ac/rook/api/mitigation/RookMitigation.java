/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.mitigation;

import ac.rook.api.check.RookCheck;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.time.Duration;
import java.util.Optional;

/**
 * A mitigation of a player, started by a check or a plugin.
 *
 * <p>Safe from any thread.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookMitigation {

    /**
     * Returns the type of the mitigation.
     *
     * @return the type
     * @since 1.0.0
     */
    RookMitigationType type();

    /**
     * Returns the factor the mitigation scales by, {@code 0} if it cancels.
     *
     * @return the factor, from {@code 0} to below {@code 1}
     * @since 1.0.0
     */
    double factor();

    /**
     * Returns the check that started it.
     *
     * @return the check, empty if a plugin started it
     * @since 1.0.0
     */
    Optional<RookCheck> check();

    /**
     * Returns the plugin that started it.
     *
     * @return the plugin, empty if a check started it
     * @since 1.0.0
     */
    Optional<Plugin> plugin();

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
     * Ends the mitigation. Any plugin can do this, not only the one that started it. Does nothing if it already ended.
     *
     * <p>Returns immediately. The mitigation ends on the player's connection thread, before their next packet. The next
     * flag of a check can start it again.
     *
     * @param plugin the plugin that ends it
     * @return {@code false} if it already ended
     * @since 1.0.0
     */
    boolean end(Plugin plugin);
}
