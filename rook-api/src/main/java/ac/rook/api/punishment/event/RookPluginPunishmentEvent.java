/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.punishment.event;

import ac.rook.api.alert.RookPluginAlert;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a punishment of {@link ac.rook.api.punishment.RookPunishments#punish} runs. The plugin that called it
 * receives the event too.
 *
 * <p>Raised on the thread that called {@code punish}. The player may be offline.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookPluginPunishmentEvent extends RookPunishmentEvent {

    /**
     * Returns the plugin that punishes the player.
     *
     * @return the plugin
     * @since 1.0.0
     */
    Plugin plugin();

    /**
     * Returns the values for the placeholders of the command.
     *
     * @return the alert
     * @since 1.0.0
     */
    RookPluginAlert alert();
}
