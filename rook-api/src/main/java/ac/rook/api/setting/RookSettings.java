/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.setting;

import ac.rook.api.RookRegistration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and overrides the settings of Rook.
 *
 * <p>Safe from any thread. Overrides are not written to the configuration files and stay active after a reload.
 *
 * {@snippet :
 * RookRegistration event = rook.settings().override(plugin, RookSetting.PUNISH, false);
 * // nobody is punished until
 * event.close();
 * }
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookSettings {

    /**
     * Lists every setting, first those of the server and then those of each check.
     *
     * @return an immutable list
     * @since 1.0.0
     */
    List<RookSetting<?>> all();

    /**
     * Returns the current value of a setting, including overrides.
     *
     * @param setting the setting
     * @param <T> the type of the value
     * @return the value
     * @throws IllegalArgumentException if the setting belongs to an unknown check
     * @since 1.0.0
     */
    <T> T get(RookSetting<T> setting);

    /**
     * Overrides a setting until the registration is closed or the plugin is disabled. If several plugins override the
     * same setting, the last one applies. When that one ends, the previous one applies again.
     *
     * <p>The override applies to all online players as soon as this method returns. If the value changes, a
     * {@link ac.rook.api.setting.event.RookSettingOverrideEvent} is raised.
     *
     * @param plugin the plugin that overrides it
     * @param setting the setting
     * @param value the value
     * @param <T> the type of the value
     * @return the registration. Closing it ends the override
     * @throws IllegalArgumentException if a number is below 0, a command is not in {@code checks.yml}, or the setting
     *     belongs to an unknown check
     * @throws IllegalStateException if the plugin is not enabled
     * @since 1.0.0
     */
    <T> RookRegistration override(Plugin plugin, RookSetting<T> setting, T value);

    /**
     * Reloads the configuration files, like {@code /rook reload}.
     *
     * <p>Returns immediately. A {@link ac.rook.api.setting.event.RookReloadEvent} contains the changes.
     *
     * @param plugin the plugin that requests it
     * @return a future that completes once the new configuration is active. It fails if a file could not be read, and
     *     the configuration then does not change
     * @throws IllegalStateException if the plugin is not enabled
     * @since 1.0.0
     */
    CompletableFuture<Void> reload(Plugin plugin);
}
