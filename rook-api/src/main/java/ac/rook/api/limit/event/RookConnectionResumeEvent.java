/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.limit.event;

import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised after a paused connection resumed or the player left.
 *
 * <p>Raised once for every {@link RookLimitEvent} of {@link ac.rook.api.limit.RookLimit#PAUSED_CONNECTION} that was not
 * cancelled.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookConnectionResumeEvent extends RookUserEvent {}
