/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert.event;

import ac.rook.api.alert.RookPluginAlert;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before an alert sent with {@link ac.rook.api.alert.RookAlerts#send} is shown.
 *
 * <p>The plugin that sent it receives the event too.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookPluginAlertEvent extends RookAlertEvent {

    /**
     * Returns the plugin that sent the alert.
     *
     * @return the plugin
     * @since 1.0.0
     */
    Plugin plugin();

    /**
     * Returns the alert.
     *
     * @return the alert, or the last one if several are combined
     * @since 1.0.0
     */
    RookPluginAlert alert();
}
