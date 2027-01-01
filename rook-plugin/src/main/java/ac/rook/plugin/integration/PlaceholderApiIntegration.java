/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.integration;

import ac.rook.api.user.RookUsers;
import ac.rook.core.RookLogger;
import ac.rook.plugin.api.placeholder.PaperRookPlaceholders;
import ac.rook.plugin.text.server.ServerName;
import ac.rook.plugin.text.server.ServerPlaceholders;
import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.events.ExpansionsLoadedEvent;
import org.bukkit.OfflinePlayer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.UUID;

final class PlaceholderApiIntegration implements Integration, Listener {

    private final Plugin rook;
    private final RookExpansion expansion;
    private final ServerPlaceholders placeholders;
    private final ServerName serverName;

    public PlaceholderApiIntegration(
            Plugin rook,
            RookUsers users,
            PaperRookPlaceholders values,
            ServerPlaceholders placeholders,
            ServerName serverName) {
        this.rook = rook;
        this.expansion = new RookExpansion(rook, users, values);
        this.placeholders = placeholders;
        this.serverName = serverName;
    }

    @Override
    public void start() {
        placeholders.source(this::value);
        serverName.refresh();
        rook.getServer().getPluginManager().registerEvents(this, rook);
        if (!expansion.register()) {
            RookLogger.LOG.warn("Failed to register the PlaceholderAPI expansion");
        }
    }

    @Override
    public void stop() {
        expansion.unregister();
        HandlerList.unregisterAll(this);
        placeholders.source(ServerPlaceholders.NONE);
        serverName.refresh();
    }

    // PlaceholderAPI loads its expansions once the server has started
    @EventHandler
    public void onExpansionsLoaded(ExpansionsLoadedEvent event) {
        serverName.refresh();
        String name = serverName.get();
        if (ServerPlaceholders.in(name)) {
            RookLogger.LOG.warn("Unknown placeholder in server-name: {}", name);
        }
    }

    private String value(Optional<UUID> player, String placeholder) {
        OfflinePlayer of = player.map(rook.getServer()::getOfflinePlayer).orElse(null);
        return PlaceholderAPI.setPlaceholders(of, placeholder);
    }
}
