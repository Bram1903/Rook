/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.event;

import ac.rook.plugin.api.event.listen.Subscriber;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

public final class EventListeners<E extends PaperEvent> {

    private static final Comparator<Subscriber> ORDER =
            Comparator.comparing(Subscriber::async).thenComparing(Subscriber::priority);

    @Getter(AccessLevel.PACKAGE)
    private final Class<E> type;

    private final AtomicReference<Subscriber[]> subscribers = new AtomicReference<>(new Subscriber[0]);

    EventListeners(Class<E> type) {
        this.type = type;
    }

    public boolean empty() {
        return subscribers.get().length == 0;
    }

    public boolean call(E event) {
        return cancelledBy(event).isPresent();
    }

    // calls every subscriber, and names the plugin that cancelled the event
    public Optional<String> cancelledBy(E event) {
        Optional<String> plugin = Optional.empty();
        for (Subscriber subscriber : subscribers.get()) {
            if (!subscriber.mayCancel()) {
                event.freeze();
            }
            boolean before = event.cancelled();
            if (!before || !subscriber.ignoresCancelled()) {
                subscriber.pass(event);
            }
            if (event.cancelled() != before) {
                plugin = before
                        ? Optional.empty()
                        : Optional.of(subscriber.plugin().getName());
            }
        }
        event.freeze();
        return plugin;
    }

    List<Subscriber> subscribers() {
        return List.of(subscribers.get());
    }

    void add(Subscriber subscriber) {
        subscribers.updateAndGet(before -> {
            List<Subscriber> after = new ArrayList<>(List.of(before));
            after.add(subscriber);
            after.sort(ORDER);
            return after.toArray(Subscriber[]::new);
        });
    }

    void remove(Subscriber subscriber) {
        subscribers.updateAndGet(before -> {
            List<Subscriber> after = new ArrayList<>(List.of(before));
            after.remove(subscriber);
            return after.toArray(Subscriber[]::new);
        });
    }
}
