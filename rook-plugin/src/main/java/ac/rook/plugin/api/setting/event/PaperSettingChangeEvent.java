/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.setting.event;

import ac.rook.api.setting.RookSetting;
import ac.rook.api.setting.event.RookSettingChangeEvent;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.api.event.PaperEvent;
import ac.rook.plugin.api.setting.SettingBindings;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Optional;
import java.util.Set;

@Getter
abstract class PaperSettingChangeEvent extends PaperEvent implements RookSettingChangeEvent {

    @Getter(AccessLevel.NONE)
    private final SettingBindings bindings;

    @Getter(AccessLevel.NONE)
    private final RookConfig before;

    @Getter(AccessLevel.NONE)
    private final RookConfig after;

    private final Set<RookSetting<?>> changed;
    private final Optional<Plugin> plugin;

    PaperSettingChangeEvent(SettingBindings bindings, RookConfig before, RookConfig after, @Nullable Plugin plugin) {
        this.bindings = bindings;
        this.before = before;
        this.after = after;
        this.changed = Collections.unmodifiableSet(bindings.changed(before, after));
        this.plugin = Optional.ofNullable(plugin);
    }

    @Override
    public <T> T before(RookSetting<T> setting) {
        return bindings.read(before, setting);
    }

    @Override
    public <T> T after(RookSetting<T> setting) {
        return bindings.read(after, setting);
    }
}
