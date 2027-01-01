/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.post;

import ac.rook.api.RookRegistration;
import ac.rook.api.event.RookEvents;
import ac.rook.api.event.RookListenerBuilder;
import ac.rook.api.event.RookPriority;
import ac.rook.api.user.event.RookUserEvent;
import org.bukkit.plugin.Plugin;

public abstract class WebhookPost<E extends RookUserEvent> {

    private final Class<E> event;

    protected WebhookPost(Class<E> event) {
        this.event = event;
    }

    public final RookRegistration listen(RookEvents events, Plugin plugin) {
        return listener(events.listen(plugin, event)
                        .priority(RookPriority.MONITOR)
                        .ignoreCancelled())
                .subscribe(this::on);
    }

    public void flush() {}

    protected abstract void on(E event);

    protected RookListenerBuilder<E> listener(RookListenerBuilder<E> listener) {
        return listener;
    }
}
