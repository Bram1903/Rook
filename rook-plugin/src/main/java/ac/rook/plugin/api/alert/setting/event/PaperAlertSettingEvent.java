/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.setting.event;

import ac.rook.api.alert.setting.event.RookAlertSettingEvent;
import ac.rook.plugin.api.event.PaperEvent;
import lombok.Getter;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

@Getter
abstract class PaperAlertSettingEvent extends PaperEvent implements RookAlertSettingEvent {

    private final UUID viewer;
    private final Optional<Plugin> plugin;

    PaperAlertSettingEvent(UUID viewer, @Nullable Plugin plugin) {
        this.viewer = viewer;
        this.plugin = Optional.ofNullable(plugin);
    }
}
