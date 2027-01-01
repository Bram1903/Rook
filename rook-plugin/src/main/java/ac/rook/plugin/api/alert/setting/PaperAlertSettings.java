/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.setting;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.setting.RookAlertSettings;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.UUID;

import static ac.rook.plugin.staff.alert.shown.Snapshots.kind;

public record PaperAlertSettings(AlertViewers viewers, UUID viewer) implements RookAlertSettings {

    @Override
    public boolean watching(RookAlertFeed feed) {
        return viewers.of(kind(feed)).on(viewer);
    }

    @Override
    public boolean watching(Plugin plugin, RookAlertFeed feed, boolean watching) {
        return viewers.of(kind(feed)).set(viewer, watching, plugin).isEmpty();
    }

    @Override
    public Optional<UUID> focus() {
        return viewers.focus(viewer);
    }

    @Override
    public boolean focus(Plugin plugin, UUID player) {
        return viewers.focus(viewer, player, plugin).isEmpty();
    }

    @Override
    public boolean unfocus(Plugin plugin) {
        return viewers.unfocus(viewer, plugin).isEmpty();
    }

    @Override
    public boolean testAlerts() {
        return viewers.tests().on(viewer);
    }

    @Override
    public boolean testAlerts(Plugin plugin, boolean on) {
        return viewers.tests().set(viewer, on, plugin).isEmpty();
    }
}
