/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.event.listen;

import ac.rook.api.event.RookEvent;
import ac.rook.api.event.RookListener;
import ac.rook.core.RookLogger;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

final class ListenerCall {

    private static final long SLOW_NANOS = TimeUnit.MILLISECONDS.toNanos(5);
    private static final long WARNING_INTERVAL_NANOS = TimeUnit.MINUTES.toNanos(1);

    @Getter(AccessLevel.PACKAGE)
    private final Plugin plugin;

    @Getter(AccessLevel.PACKAGE)
    private final String event;

    private final RookListener<RookEvent> listener;
    private final AtomicInteger failures = new AtomicInteger();
    private volatile long nextWarningNanos = System.nanoTime();
    private volatile boolean closed;

    ListenerCall(Plugin plugin, String event, RookListener<RookEvent> listener) {
        this.plugin = plugin;
        this.event = event;
        this.listener = listener;
    }

    void run(RookEvent event) {
        if (closed) {
            return;
        }
        try {
            listener.on(event);
        } catch (Throwable failure) { // SimplePluginManager.fireEvent, an Error would close the player's connection
            if (failures.getAndIncrement() == 0) {
                RookLogger.LOG.warn("Failed to pass event {} to {}", this.event, plugin.getName(), failure);
            }
        }
    }

    void timed(RookEvent event) {
        long started = System.nanoTime();
        run(event);
        long ended = System.nanoTime();
        if (ended - started > SLOW_NANOS && ended - nextWarningNanos >= 0) {
            nextWarningNanos = ended + WARNING_INTERVAL_NANOS;
            long millis = TimeUnit.NANOSECONDS.toMillis(ended - started);
            RookLogger.LOG.warn("Slow listener: {} took {} ms for {}", plugin.getName(), millis, this.event);
        }
    }

    void close() {
        closed = true;
        if (failures.get() > 1) {
            RookLogger.LOG.warn("Failed to pass event {} to {} {} times", event, plugin.getName(), failures.get());
        }
    }
}
