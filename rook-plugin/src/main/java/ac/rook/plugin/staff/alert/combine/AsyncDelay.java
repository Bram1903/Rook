/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.combine;

import ac.rook.core.RookLogger;
import org.bukkit.plugin.Plugin;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.ObjIntConsumer;

// runs tasks off the main thread, one after another in the order they are due
public final class AsyncDelay implements ObjIntConsumer<Runnable> {

    private final Plugin plugin;
    private final Queue<Runnable> due = new ConcurrentLinkedQueue<>();
    private final AtomicInteger waiting = new AtomicInteger();

    public AsyncDelay(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void accept(Runnable task, int millis) {
        if (!plugin.isEnabled()) {
            // a plugin that stops cannot start a task, and flushes what still waits
            if (millis <= 0) {
                task.run();
            }
        } else if (millis > 0) {
            plugin.getServer()
                    .getAsyncScheduler()
                    .runDelayed(plugin, _ -> add(task, this::runDue), millis, TimeUnit.MILLISECONDS);
        } else {
            add(task, () -> plugin.getServer().getAsyncScheduler().runNow(plugin, _ -> runDue()));
        }
    }

    private void add(Runnable task, Runnable start) {
        due.add(task);
        if (waiting.getAndIncrement() == 0) {
            start.run();
        }
    }

    private void runDue() {
        do {
            Runnable next = due.remove();
            try {
                next.run();
            } catch (RuntimeException failure) {
                RookLogger.LOG.warn("Failed to send an alert", failure);
            }
        } while (waiting.decrementAndGet() > 0);
    }
}
