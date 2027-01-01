/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.event;

import ac.rook.api.event.RookCancellable;
import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a player is recorded. If it is cancelled, this connection is not recorded and anything recorded so far
 * is deleted.
 *
 * <p>Raised on the player's connection thread, after the {@link ac.rook.api.user.event.RookJoinEvent}. It is raised
 * again with {@link #automatic()} {@code false} before an automatic recording becomes a requested one. If a plugin
 * requested it, that is on the thread of the plugin. If that event is cancelled, the recording stays automatic.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookRecordingStartEvent extends RookUserEvent, RookCancellable {

    /**
     * Returns whether the recording is automatic, because {@code recordings.everyone} in {@code config.yml} is on.
     *
     * @return {@code false} if it was requested with {@code /rook record} or by a plugin
     * @since 1.0.0
     */
    boolean automatic();
}
