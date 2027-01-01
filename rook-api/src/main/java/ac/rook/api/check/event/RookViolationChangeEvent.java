/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.check.event;

import ac.rook.api.check.RookCheck;
import ac.rook.api.event.RookCancellable;
import ac.rook.api.user.event.RookUserEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;

/**
 * Raised before a plugin sets or clears violations of a player, or the last punishment of a check clears them all. If
 * it is cancelled, the violations do not change. A punishment still runs.
 *
 * <p>Not raised for the violation of a flag, see {@link RookFlagEvent}, or when violations decay. Raised on the thread
 * that makes the change. For a punishment that is the player's connection thread.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookViolationChangeEvent extends RookUserEvent, RookCancellable {

    /**
     * Returns the check whose violations change.
     *
     * @return the check, empty if the violations of every check are cleared
     * @since 1.0.0
     */
    Optional<RookCheck> check();

    /**
     * Returns the new number of violations.
     *
     * @return the violations, {@code 0} if they are cleared
     * @since 1.0.0
     */
    int violations();

    /**
     * Returns the plugin that makes the change.
     *
     * @return the plugin, empty for a punishment
     * @since 1.0.0
     */
    Optional<Plugin> plugin();
}
