/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.registration;

import ac.rook.api.RookRegistration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class Registrations implements Listener {

    private final Plugin rook;
    private final Map<Plugin, Set<Registration>> active = new ConcurrentHashMap<>();

    public Registrations(Plugin rook) {
        this.rook = rook;
    }

    public static void requireEnabled(Plugin plugin) {
        if (!plugin.isEnabled()) {
            throw new IllegalStateException("Plugin " + plugin.getName() + " is not enabled");
        }
    }

    public RookRegistration register(Plugin plugin, Runnable start, Runnable end) {
        requireEnabled(plugin);
        start.run();
        Set<Registration> ofPlugin = active.computeIfAbsent(plugin, _ -> ConcurrentHashMap.newKeySet());
        Registration registration = new Registration(end, ofPlugin::remove);
        ofPlugin.add(registration);
        return registration;
    }

    // Rook closes its own registrations as it stops, after the events of its last recordings
    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        if (event.getPlugin() != rook) {
            disabled(event.getPlugin());
        }
    }

    public void disabled(Plugin plugin) {
        Set<Registration> ofPlugin = active.remove(plugin);
        if (ofPlugin != null) {
            List.copyOf(ofPlugin).forEach(Registration::close);
        }
    }
}
