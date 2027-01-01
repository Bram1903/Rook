/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert.event;

import ac.rook.api.check.event.RookCheckEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a flag is shown to staff who have {@link ac.rook.api.alert.RookAlertFeed#VERBOSE} on.
 *
 * <p>Raised for every flag and never combined, so it can be raised often. To cancel the flag itself, use
 * {@link ac.rook.api.check.event.RookFlagEvent}.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookVerboseAlertEvent extends RookAlertEvent, RookCheckEvent {}
