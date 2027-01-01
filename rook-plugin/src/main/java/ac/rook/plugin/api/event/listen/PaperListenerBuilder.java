/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.event.listen;

import ac.rook.api.RookRegistration;
import ac.rook.api.event.RookEvent;
import ac.rook.api.event.RookListener;
import ac.rook.api.event.RookListenerBuilder;
import ac.rook.api.event.RookPriority;
import org.bukkit.plugin.Plugin;

import java.util.function.Function;

public final class PaperListenerBuilder<E extends RookEvent> implements RookListenerBuilder<E> {

    private final Plugin plugin;
    private final Class<E> type;
    private final Function<Subscriber, RookRegistration> register;
    private RookPriority priority = RookPriority.NORMAL;
    private boolean ignoresCancelled;
    private boolean async;

    public PaperListenerBuilder(Plugin plugin, Class<E> type, Function<Subscriber, RookRegistration> register) {
        this.plugin = plugin;
        this.type = type;
        this.register = register;
    }

    @Override
    public RookListenerBuilder<E> priority(RookPriority priority) {
        this.priority = priority;
        return this;
    }

    @Override
    public RookListenerBuilder<E> ignoreCancelled() {
        ignoresCancelled = true;
        return this;
    }

    @Override
    public RookListenerBuilder<E> async() {
        async = true;
        return this;
    }

    @Override
    public RookRegistration subscribe(RookListener<? super E> listener) {
        RookListener<RookEvent> typed = event -> listener.on(type.cast(event));
        ListenerCall call = new ListenerCall(plugin, type.getSimpleName(), typed);
        return register.apply(new Subscriber(call, priority, ignoresCancelled, async));
    }
}
