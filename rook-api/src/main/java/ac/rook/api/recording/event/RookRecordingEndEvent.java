/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.event;

import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised after the recording of a player ended.
 *
 * <p>Raised once for every recording that raised a {@link RookRecordingStartEvent}. If the recording is saved, a
 * {@link RookRecordingSaveEvent} follows once the file is complete.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookRecordingEndEvent extends RookUserEvent {}
