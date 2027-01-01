/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.event;

import ac.rook.api.RookRegistration;
import ac.rook.api.event.RookEvent;
import ac.rook.api.event.RookEvents;
import ac.rook.api.event.RookListener;
import ac.rook.api.event.RookListenerBuilder;
import ac.rook.api.event.RookSubscriber;
import ac.rook.plugin.api.event.listen.PaperListenerBuilder;
import ac.rook.plugin.api.event.listen.Subscriber;
import ac.rook.plugin.api.registration.Registrations;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class PaperRookEvents implements RookEvents {

    private final Registrations registrations;
    private final List<EventListeners<?>> raised = new CopyOnWriteArrayList<>();

    public PaperRookEvents(Registrations registrations) {
        this.registrations = registrations;
    }

    public <E extends PaperEvent> EventListeners<E> listeners(Class<E> type) {
        for (EventListeners<?> listeners : raised) {
            if (listeners.type() == type) {
                throw new IllegalStateException(type.getSimpleName() + " is raised in one place only");
            }
        }
        EventListeners<E> listeners = new EventListeners<>(type);
        raised.add(listeners);
        return listeners;
    }

    @Override
    public <E extends RookEvent> RookRegistration subscribe(
            Plugin plugin, Class<E> type, RookListener<? super E> listener) {
        return listen(plugin, type).subscribe(listener);
    }

    @Override
    public <E extends RookEvent> RookListenerBuilder<E> listen(Plugin plugin, Class<E> type) {
        List<EventListeners<?>> matching = listenersOf(type);
        return new PaperListenerBuilder<>(plugin, type, subscriber -> register(subscriber, matching));
    }

    @Override
    public List<RookSubscriber> subscribers(Class<? extends RookEvent> type) {
        return listenersOf(type).stream()
                .flatMap(listeners -> listeners.subscribers().stream())
                .distinct()
                .map(RookSubscriber.class::cast)
                .toList();
    }

    private RookRegistration register(Subscriber subscriber, List<EventListeners<?>> matching) {
        return registrations.register(
                subscriber.plugin(), () -> matching.forEach(listeners -> listeners.add(subscriber)), () -> {
                    matching.forEach(listeners -> listeners.remove(subscriber));
                    subscriber.close();
                });
    }

    private List<EventListeners<?>> listenersOf(Class<? extends RookEvent> type) {
        List<EventListeners<?>> matching = raised.stream()
                .filter(listeners -> type.isAssignableFrom(listeners.type()))
                .toList();
        if (matching.isEmpty()) {
            throw new IllegalArgumentException("Not an event of Rook: " + type.getName());
        }
        return matching;
    }
}
