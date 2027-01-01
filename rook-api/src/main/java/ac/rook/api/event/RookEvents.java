/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.event;

import ac.rook.api.RookRegistration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

/**
 * Registers listeners for Rook's events.
 *
 * <p>Safe from any thread. A listener also receives the subtypes of its event type, so a listener for
 * {@code RookUserEvent.class} receives every event about a player. Events without a listener are not created.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookEvents {

    /**
     * Registers a listener with {@link RookPriority#NORMAL}. It is called on the thread that raises the event.
     *
     * @param plugin the plugin the listener belongs to
     * @param type the event type, such as {@code RookFlagEvent.class}
     * @param listener the listener
     * @param <E> the event type
     * @return the registration
     * @throws IllegalArgumentException if the type is not an event of Rook
     * @throws IllegalStateException if the plugin is not enabled
     * @see #listen(Plugin, Class)
     * @since 1.0.0
     */
    <E extends RookEvent> RookRegistration subscribe(Plugin plugin, Class<E> type, RookListener<? super E> listener);

    /**
     * Creates a builder to register a listener with a priority, without cancelled events or async.
     *
     * {@snippet :
     * rook.events().listen(plugin, RookFlagEvent.class)
     *         .async()
     *         .subscribe(event -> store(event));
     * }
     *
     * @param plugin the plugin the listener belongs to
     * @param type the event type, such as {@code RookFlagEvent.class}
     * @param <E> the event type
     * @return the builder. The listener is registered with {@link RookListenerBuilder#subscribe(RookListener)}
     * @throws IllegalArgumentException if the type is not an event of Rook
     * @since 1.0.0
     */
    <E extends RookEvent> RookListenerBuilder<E> listen(Plugin plugin, Class<E> type);

    /**
     * Lists the listeners of an event type and its subtypes, in the order they are called.
     *
     * @param type the event type
     * @return an immutable snapshot
     * @throws IllegalArgumentException if the type is not an event of Rook
     * @since 1.0.0
     */
    List<RookSubscriber> subscribers(Class<? extends RookEvent> type);
}
