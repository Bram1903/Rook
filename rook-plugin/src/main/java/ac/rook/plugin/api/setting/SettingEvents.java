/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.setting;

import ac.rook.core.config.RookConfig;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.setting.event.PaperReloadEvent;
import ac.rook.plugin.api.setting.event.PaperSettingOverrideEvent;
import ac.rook.plugin.config.reload.ConfigChanges;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

public final class SettingEvents implements ConfigChanges {

    private final SettingBindings bindings;
    private final EventListeners<PaperReloadEvent> reloads;
    private final EventListeners<PaperSettingOverrideEvent> overrides;

    public SettingEvents(PaperRookEvents events, SettingBindings bindings) {
        this.bindings = bindings;
        this.reloads = events.listeners(PaperReloadEvent.class);
        this.overrides = events.listeners(PaperSettingOverrideEvent.class);
    }

    @Override
    public void reloaded(RookConfig before, RookConfig after, @Nullable Plugin by) {
        if (!reloads.empty()) {
            reloads.call(new PaperReloadEvent(bindings, before, after, by));
        }
    }

    @Override
    public void overridden(RookConfig before, RookConfig after, Plugin by) {
        if (overrides.empty()) {
            return;
        }
        PaperSettingOverrideEvent event = new PaperSettingOverrideEvent(bindings, before, after, by);
        if (!event.changed().isEmpty()) {
            overrides.call(event);
        }
    }
}
