/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.setting.event;

import ac.rook.api.alert.setting.event.RookAlertFocusEvent;
import lombok.Getter;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

@Getter
public final class PaperAlertFocusEvent extends PaperAlertSettingEvent implements RookAlertFocusEvent {

    private final Optional<UUID> focus;

    public PaperAlertFocusEvent(UUID viewer, @Nullable UUID player, @Nullable Plugin plugin) {
        super(viewer, plugin);
        this.focus = Optional.ofNullable(player);
    }
}
