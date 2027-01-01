/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert;

import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.user.RookUser;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.check.violation.FlagGroup;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.text.server.ServerName;
import org.bukkit.plugin.Plugin;

// what a plugin's alert and its punishment have in the place of a check's flag
public record PluginAlerts(ServerName server) {

    public CheckAlert of(Plugin plugin, RookUser user, RookPluginAlert alert) {
        return new CheckAlert(
                server.get(),
                user.uuid(),
                user.name(),
                user.clientVersion().name(),
                PaperRookUsers.stats(user),
                alert.name(),
                plugin.getName(),
                alert.description(),
                alert.reason(),
                alert.violations(),
                alert.violations(),
                1,
                alert.details(),
                FlagGroup.named(alert.name()),
                false);
    }
}
