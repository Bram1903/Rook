/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.api.alert.RookAlerts;
import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.alert.setting.RookAlertSettings;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.alert.setting.PaperAlertSettings;
import ac.rook.plugin.staff.alert.AlertProcessor;
import ac.rook.plugin.staff.alert.shown.ShownMessage;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.alert.viewer.OnlineViewers;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.plugin.Plugin;

import java.util.Set;
import java.util.UUID;

import static ac.rook.plugin.staff.alert.shown.Snapshots.kind;

public final class PaperRookAlerts implements RookAlerts {

    private final AlertViewers viewers;
    private final OnlineViewers online;
    private final AlertProcessor processor;
    private final PluginAlerts pluginAlerts;

    public PaperRookAlerts(OnlineViewers online, AlertProcessor processor, PluginAlerts pluginAlerts) {
        this.viewers = online.viewers();
        this.online = online;
        this.processor = processor;
        this.pluginAlerts = pluginAlerts;
    }

    @Override
    public RookAlertSettings settings(UUID viewer) {
        return new PaperAlertSettings(viewers, viewer);
    }

    @Override
    public Set<UUID> viewers(RookAlertFeed feed) {
        return online.watching(kind(feed));
    }

    @Override
    public Set<UUID> viewers(RookAlertFeed feed, UUID player) {
        return online.watching(kind(feed), player);
    }

    @Override
    public void send(Plugin plugin, RookUser user, RookPluginAlert alert) {
        processor.alert(user, pluginAlerts.of(plugin, user, alert), plugin, alert);
    }

    @Override
    public void show(RookAlertSnapshot alert) {
        processor.show(alert);
    }

    @Override
    public void show(RookAlertFeed feed, UUID player, Component message) {
        processor.show(new ShownMessage(kind(feed), player, () -> message, () -> Placeholders.plain(message)));
    }

    @Override
    public Component message(RookAlertSnapshot alert) {
        return processor.message(alert);
    }
}
