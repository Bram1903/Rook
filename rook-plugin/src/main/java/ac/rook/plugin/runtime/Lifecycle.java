/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.runtime;

import ac.rook.core.RookLogger;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

// stops what was started in reverse order, so nothing runs without what it uses
public final class Lifecycle {

    private final Plugin plugin;
    private final Deque<Runnable> stops = new ArrayDeque<>();

    public Lifecycle(Plugin plugin) {
        this.plugin = plugin;
    }

    public <T> T started(T part, Consumer<T> stop) {
        stops.push(() -> stop.accept(part));
        return part;
    }

    public <L extends Listener> L listen(L listener) {
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        return started(listener, HandlerList::unregisterAll);
    }

    public void stop() {
        while (!stops.isEmpty()) {
            try {
                stops.pop().run();
            } catch (RuntimeException failure) {
                RookLogger.LOG.error("Failed to shut down cleanly", failure);
            }
        }
    }
}
