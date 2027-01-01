/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.event;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.alert.event.RookPluginAlertEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.alert.CheckAlert;
import ac.rook.plugin.api.event.PaperUserEvent;
import ac.rook.plugin.staff.alert.shown.Snapshots;
import lombok.Getter;
import org.bukkit.plugin.Plugin;

@Getter
public final class PaperPluginAlertEvent extends PaperUserEvent implements RookPluginAlertEvent {

    private final Plugin plugin;
    private final RookPluginAlert alert;
    private final int count;

    private final RookAlertSnapshot snapshot;

    public PaperPluginAlertEvent(RookUser user, Plugin plugin, RookPluginAlert alert, CheckAlert shown) {
        super(user);
        this.plugin = plugin;
        this.alert = alert;
        this.count = shown.count();
        this.snapshot = Snapshots.of(shown);
    }

    @Override
    public RookAlertFeed feed() {
        return RookAlertFeed.CHECKS;
    }
}
