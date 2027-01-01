/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.event.listen;

import ac.rook.api.event.RookEvent;
import ac.rook.core.RookLogger;

import java.util.Queue;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

final class AsyncQueue {

    static final int SIZE = 1024;

    private final ListenerCall call;
    private final Queue<RookEvent> waiting = new ArrayBlockingQueue<>(SIZE);
    private final AtomicBoolean running = new AtomicBoolean();
    private final AtomicBoolean warned = new AtomicBoolean();

    AsyncQueue(ListenerCall call) {
        this.call = call;
    }

    void add(RookEvent event) {
        if (!waiting.offer(event)) {
            warnOnce();
            return;
        }
        if (running.compareAndSet(false, true)) {
            Thread.startVirtualThread(this::drain);
        }
    }

    private void drain() {
        do {
            for (RookEvent event = waiting.poll(); event != null; event = waiting.poll()) {
                call.run(event);
            }
            running.set(false);
            // an event added after the last poll started no thread, since this one was still running
        } while (!waiting.isEmpty() && running.compareAndSet(false, true));
    }

    private void warnOnce() {
        if (warned.compareAndSet(false, true)) {
            RookLogger.LOG.warn(
                    "Dropped {} for {}: {} events are already queued for its async listener",
                    call.event(),
                    call.plugin().getName(),
                    SIZE);
        }
    }
}
