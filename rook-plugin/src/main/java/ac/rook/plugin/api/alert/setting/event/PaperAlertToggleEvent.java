/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.setting.event;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.setting.event.RookAlertToggleEvent;
import lombok.Getter;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

@Getter
public final class PaperAlertToggleEvent extends PaperAlertSettingEvent implements RookAlertToggleEvent {

    private final RookAlertFeed feed;
    private final boolean watching;

    public PaperAlertToggleEvent(UUID viewer, RookAlertFeed feed, boolean watching, @Nullable Plugin plugin) {
        super(viewer, plugin);
        this.feed = feed;
        this.watching = watching;
    }
}
