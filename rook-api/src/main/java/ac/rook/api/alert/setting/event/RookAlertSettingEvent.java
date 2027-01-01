/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert.setting.event;

import ac.rook.api.event.RookCancellable;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;
import java.util.UUID;

/**
 * Raised before the {@link ac.rook.api.alert.setting.RookAlertSettings} of a staff member change, by a command, a GUI
 * or a plugin. If it is cancelled, the staff member sees which plugin did it.
 *
 * <p>It is a {@link RookAlertToggleEvent}, a {@link RookAlertFocusEvent} or a {@link RookAlertTestEvent}. Later
 * releases may add more. Raised on the thread that makes the change, and only if something changes.
 *
 * {@snippet :
 * rook.events().subscribe(plugin, RookAlertToggleEvent.class, event -> {
 *     if (event.watching() && !inStaffMode(event.viewer())) {
 *         event.cancelled(true);
 *     }
 * }); }
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookAlertSettingEvent extends RookCancellable {

    /**
     * Returns the staff member.
     *
     * @return their UUID. They may be offline if a plugin makes the change
     * @since 1.0.0
     */
    UUID viewer();

    /**
     * Returns the plugin that makes the change. A plugin that syncs settings between servers can use it to ignore its
     * own changes.
     *
     * @return the plugin, empty if the staff member or Rook makes the change
     * @since 1.0.0
     */
    Optional<Plugin> plugin();
}
