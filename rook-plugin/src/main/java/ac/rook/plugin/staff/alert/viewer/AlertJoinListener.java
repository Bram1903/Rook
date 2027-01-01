/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.viewer;

import ac.rook.core.alert.AlertKind;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.command.CommandText;
import ac.rook.plugin.staff.command.alerts.TestCommand;
import ac.rook.plugin.text.Placeholders;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public final class AlertJoinListener implements Listener {

    private final ConfigHolder config;
    private final AlertViewers viewers;

    public AlertJoinListener(ConfigHolder config, AlertViewers viewers) {
        this.config = config;
        this.viewers = viewers;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        CommandText text = config.current().messages().command();
        if (sees(player, AlertKind.CHECKS)) {
            send(player, text.alerts().enabled());
        }
        if (sees(player, AlertKind.VERBOSE)) {
            send(player, text.verbose().enabled());
        }
        if (sees(player, AlertKind.MITIGATIONS)) {
            send(player, text.mitigations().enabled());
        }
        if (sees(player, AlertKind.CONNECTION)) {
            send(player, text.connection().enabled());
        }
        if (player.hasPermission(TestCommand.INFO.permission())) {
            startTest(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        viewers.left(event.getPlayer().getUniqueId());
    }

    private boolean sees(Player player, AlertKind kind) {
        return player.hasPermission(OnlineViewers.permission(kind))
                && viewers.of(kind).on(player.getUniqueId());
    }

    private void startTest(Player player) {
        UUID id = player.getUniqueId();
        if (config.current().alerts().onJoin().contains(AlertKind.TEST)) {
            viewers.tests().setUnlessChosen(id, true);
        }
        if (viewers.tests().on(id)) {
            send(player, config.current().messages().command().test().enabled());
        }
    }

    private static void send(Player player, Message message) {
        player.sendMessage(Placeholders.message(message));
    }
}
