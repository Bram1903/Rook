/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.integration;

import ac.rook.core.RookLogger;
import ac.rook.plugin.api.placeholder.PaperRookPlaceholders;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.integration.ban.AdvancedBanIntegration;
import ac.rook.plugin.integration.ban.LiteBansIntegration;
import ac.rook.plugin.player.Players;
import ac.rook.plugin.punishment.external.ExternalPunishments;
import ac.rook.plugin.text.server.ServerName;
import ac.rook.plugin.text.server.ServerPlaceholders;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class IntegrationRunner implements Listener {

    private final PluginManager plugins;
    private final List<SupportedPlugin> supported;
    private final Map<String, Integration> running = new LinkedHashMap<>();

    public IntegrationRunner(PluginManager plugins, List<SupportedPlugin> supported) {
        this.plugins = plugins;
        this.supported = List.copyOf(supported);
    }

    public static IntegrationRunner standard(
            Plugin rook,
            PaperRookUsers users,
            PaperRookPlaceholders values,
            ServerPlaceholders placeholders,
            ServerName serverName,
            ExternalPunishments punishments,
            Players players) {
        return new IntegrationRunner(
                rook.getServer().getPluginManager(),
                List.of(
                        new SupportedPlugin(
                                "PlaceholderAPI",
                                () -> new PlaceholderApiIntegration(rook, users, values, placeholders, serverName)),
                        new SupportedPlugin("LuckPerms", () -> new LuckPermsIntegration(players.bypass())),
                        new SupportedPlugin("LiteBans", () -> new LiteBansIntegration(punishments)),
                        new SupportedPlugin("AdvancedBan", () -> new AdvancedBanIntegration(rook, punishments)),
                        hidesHealth("PolarLoader", players),
                        hidesHealth("AntiHealthIndicator", players)));
    }

    private static SupportedPlugin hidesHealth(String plugin, Players players) {
        return new SupportedPlugin(plugin, () -> new HealthIntegration(players.hiddenHealth(), plugin));
    }

    public void start() {
        supported.stream()
                .map(SupportedPlugin::name)
                .filter(plugins::isPluginEnabled)
                .forEach(this::start);
    }

    public void stop() {
        List.copyOf(running.keySet()).forEach(this::stop);
    }

    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        start(event.getPlugin().getName());
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        stop(event.getPlugin().getName());
    }

    void start(String name) {
        supported.stream()
                .filter(plugin -> plugin.name().equals(name) && !running.containsKey(name))
                .forEach(this::start);
    }

    void stop(String plugin) {
        Integration integration = running.remove(plugin);
        if (integration == null) {
            return;
        }
        try {
            integration.stop();
        } catch (Exception | LinkageError failure) {
            RookLogger.LOG.warn("Failed to end the integration with {}", plugin, failure);
        }
    }

    private void start(SupportedPlugin plugin) {
        try {
            Integration integration = plugin.integration().get();
            integration.start();
            running.put(plugin.name(), integration);
            RookLogger.LOG.debug("Integrated with {}", plugin.name());
        } catch (Exception | LinkageError failure) {
            RookLogger.LOG.warn("Failed to integrate with {}", plugin.name(), failure);
        }
    }
}
