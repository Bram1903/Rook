/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.setting.event;

import ac.rook.api.setting.event.RookReloadEvent;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.api.setting.SettingBindings;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

public final class PaperReloadEvent extends PaperSettingChangeEvent implements RookReloadEvent {

    public PaperReloadEvent(SettingBindings bindings, RookConfig before, RookConfig after, @Nullable Plugin plugin) {
        super(bindings, before, after, plugin);
    }
}
