/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.event;

/**
 * A listener for an event type.
 *
 * @param <E> the event type
 * @since 1.0.0
 */
@FunctionalInterface
public interface RookListener<E extends RookEvent> {

    /**
     * Called for each event. Most events are raised on the connection thread of the player, and each type documents its
     * thread. Async listeners are called on a virtual thread.
     *
     * <p>Never block a connection thread, because other players share it. Schedule calls that need the server thread,
     * such as a kick. Exceptions are logged and do not affect other listeners.
     *
     * @param event the event
     * @since 1.0.0
     */
    void on(E event);
}
