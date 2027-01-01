/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.event;

import ac.rook.api.RookRegistration;
import org.jetbrains.annotations.ApiStatus;

/**
 * Registers a listener with options, see {@link RookEvents#listen}.
 *
 * <p>Not thread-safe.
 *
 * @param <E> the event type
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookListenerBuilder<E extends RookEvent> {

    /**
     * Sets the priority. The default is {@link RookPriority#NORMAL}.
     *
     * @param priority the priority
     * @return this builder
     * @since 1.0.0
     */
    RookListenerBuilder<E> priority(RookPriority priority);

    /**
     * Skips events that are already cancelled.
     *
     * @return this builder
     * @since 1.0.0
     */
    RookListenerBuilder<E> ignoreCancelled();

    /**
     * Calls the listener on a virtual thread, where it may block. It is called after all other listeners and cannot
     * cancel the event. It receives one event at a time, in the order they were raised.
     *
     * <p>Up to 1024 events are queued. When the queue is full, new events are dropped for this listener and a warning
     * is logged once.
     *
     * @return this builder
     * @since 1.0.0
     */
    RookListenerBuilder<E> async();

    /**
     * Registers the listener.
     *
     * @param listener the listener
     * @return the registration
     * @throws IllegalStateException if the plugin is not enabled
     * @since 1.0.0
     */
    RookRegistration subscribe(RookListener<? super E> listener);
}
