/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.punishment.event;

import ac.rook.api.check.event.RookCheckEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a punishment of a check runs.
 *
 * <p>Raised on the player's connection thread, after the {@link ac.rook.api.check.event.RookFlaggedEvent} of the same
 * flag. Not raised if {@code checks.punish} is off or the player is being recorded as cheating.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookCheckPunishmentEvent extends RookPunishmentEvent, RookCheckEvent {}
