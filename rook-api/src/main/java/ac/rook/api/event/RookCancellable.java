/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.event;

import org.jetbrains.annotations.ApiStatus;

/**
 * An event that can be cancelled.
 *
 * <p>Listeners also receive cancelled events, unless they use {@link RookListenerBuilder#ignoreCancelled()}. A later
 * listener can undo a cancel.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookCancellable extends RookEvent {

    /**
     * Returns whether the event is cancelled.
     *
     * @return {@code true} if the event is cancelled
     * @since 1.0.0
     */
    boolean cancelled();

    /**
     * Cancels the event or undoes a cancel.
     *
     * @param cancelled {@code true} to cancel, {@code false} to undo a cancel
     * @throws IllegalStateException if the listener has the priority {@link RookPriority#MONITOR} or is async, or every
     *     listener was already called
     * @since 1.0.0
     */
    void cancelled(boolean cancelled);
}
