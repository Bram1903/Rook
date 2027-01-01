/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.check.event;

import ac.rook.api.event.RookCancellable;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a check flags a player.
 *
 * <p>Cancelling it prevents the flag entirely: the player gets no violation, alert, mitigation or punishment. If it is
 * not cancelled, a {@link RookFlaggedEvent} follows.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookFlagEvent extends RookCheckEvent, RookCancellable {}
