/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.check.event;

import org.jetbrains.annotations.ApiStatus;

/**
 * Raised after a check flagged a player.
 *
 * <p>Raised on the player's connection thread, after a {@link RookFlagEvent} that was not cancelled. If the flag
 * punishes, the {@link ac.rook.api.punishment.event.RookCheckPunishmentEvent} comes after this event.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookFlaggedEvent extends RookCheckEvent {

    /**
     * Returns whether the flag alerts staff, as set by {@code alert} in {@code checks.yml}.
     *
     * <p>The {@link ac.rook.api.alert.event.RookCheckAlertEvent} is raised later. It may combine several flags and can
     * still be cancelled.
     *
     * @return {@code true} if the flag alerts
     * @since 1.0.0
     */
    boolean alerts();
}
