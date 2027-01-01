/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.check;

import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.Map;

/**
 * The violations of a player. Each flag of a check adds one, and they decay over time.
 *
 * <p>Safe from any thread. A change returns immediately and is applied in order on the player's connection thread, so
 * {@link #all()} contains it a moment later.
 *
 * <p>To move violations to another server, store {@link #all()} by {@link RookCheck#id()} when the player leaves, and
 * set them when they join:
 *
 * {@snippet :
 * stored.forEach((id, violations) -> rook.checks().byId(id)
 *         .ifPresent(check -> user.violations().set(plugin, check, violations)));
 * }
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookViolations {

    /**
     * Returns the violations of every check that has any.
     *
     * @return an immutable snapshot in the order of {@link RookChecks#all()}. After the player leaves, their violations
     *     keep decaying
     * @since 1.0.0
     */
    Map<RookCheck, Integer> all();

    /**
     * Sets the violations of a check. This does not alert or punish by itself, but the next flag adds to them and runs
     * a kick or ban whose violations are already reached. Does nothing if the player left.
     *
     * <p>It replaces the current violations. If the player may have been flagged since they joined, add the violations
     * of {@link #all()}.
     *
     * @param plugin the plugin that sets it
     * @param check the check
     * @param violations the violations, {@code 0} to clear them
     * @return {@code false} if another plugin cancelled the change or the player left
     * @throws IllegalArgumentException if {@code violations} is below 0 or {@code check} is not one of
     *     {@link RookChecks#all()}
     * @since 1.0.0
     */
    boolean set(Plugin plugin, RookCheck check, int violations);

    /**
     * Clears the violations of a check. Does nothing if the player left.
     *
     * @param plugin the plugin that clears it
     * @param check the check
     * @return {@code false} if another plugin cancelled the change or the player left
     * @throws IllegalArgumentException if {@code check} is not one of {@link RookChecks#all()}
     * @since 1.0.0
     */
    boolean clear(Plugin plugin, RookCheck check);

    /**
     * Clears the violations of every check, like the last punishment of a check does. If the player left, this clears
     * the violations they would have after joining again.
     *
     * @param plugin the plugin that clears them
     * @return {@code false} if another plugin cancelled the change
     * @since 1.0.0
     */
    boolean clear(Plugin plugin);
}
