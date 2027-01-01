/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.send;

import ac.rook.core.alert.Alert;
import ac.rook.core.alert.CheckAlert;
import ac.rook.plugin.staff.alert.shown.ShownMessage;
import ac.rook.plugin.staff.alert.shown.Snapshots;
import ac.rook.plugin.staff.alert.viewer.OnlineViewers;
import ac.rook.plugin.staff.command.alerts.TestCommand;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

public final class ChatAlertSender implements AlertSender {

    private final OnlineViewers viewers;
    private final AlertFormat format;

    public ChatAlertSender(OnlineViewers viewers, AlertFormat format) {
        this.viewers = viewers;
        this.format = format;
    }

    @Override
    public void send(Alert alert) {
        send(viewers.of(alert), () -> format.chat(Snapshots.of(alert)));
    }

    @Override
    public void sendVerbose(CheckAlert alert) {
        send(viewers.ofVerbose(alert), () -> format.chat(Snapshots.ofVerbose(alert)));
    }

    @Override
    public void sendTest(CheckAlert alert) {
        Player player = Bukkit.getPlayer(alert.uniqueId());
        if (player != null && player.hasPermission(TestCommand.INFO.permission())) {
            player.sendMessage(format.chat(Snapshots.of(alert)));
        }
    }

    @Override
    public void show(ShownMessage message) {
        send(viewers.of(message.kind(), message.player()), message.chat());
    }

    private static void send(List<Player> viewing, Supplier<Component> line) {
        if (!viewing.isEmpty()) {
            Component message = line.get();
            viewing.forEach(player -> player.sendMessage(message));
        }
    }
}
