/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.setting.event;

import ac.rook.api.event.RookEvent;
import ac.rook.api.setting.RookSetting;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;
import java.util.Set;

/**
 * Raised after settings changed.
 *
 * <p>It is a {@link RookReloadEvent} or a {@link RookSettingOverrideEvent}. Raised on the thread that changed the
 * settings, once they are active.
 *
 * {@snippet :
 * rook.events().subscribe(plugin, RookSettingChangeEvent.class, event -> {
 *     if (event.changed().contains(RookSetting.PUNISH)) {
 *         announce(event.after(RookSetting.PUNISH));
 *     }
 * }); }
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookSettingChangeEvent extends RookEvent {

    /**
     * Returns the settings that changed.
     *
     * @return an immutable set
     * @since 1.0.0
     */
    Set<RookSetting<?>> changed();

    /**
     * Returns the value of a setting before the change.
     *
     * @param setting the setting
     * @param <T> the type of the value
     * @return the value, the same as {@link #after} if it did not change
     * @since 1.0.0
     */
    <T> T before(RookSetting<T> setting);

    /**
     * Returns the value of a setting after the change.
     *
     * @param setting the setting
     * @param <T> the type of the value
     * @return the value
     * @since 1.0.0
     */
    <T> T after(RookSetting<T> setting);

    /**
     * Returns the plugin that changed the settings.
     *
     * @return the plugin, empty for {@code /rook reload}
     * @since 1.0.0
     */
    Optional<Plugin> plugin();
}
