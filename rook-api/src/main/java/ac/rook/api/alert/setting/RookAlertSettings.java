/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert.setting;

import ac.rook.api.alert.RookAlertFeed;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;
import java.util.UUID;

/**
 * The alert settings of one staff member.
 *
 * <p>Safe from any thread. The settings are kept until the server stops, even while the staff member is offline. Only
 * the focus ends when they leave.
 *
 * <p>Every change raises a {@link ac.rook.api.alert.setting.event.RookAlertSettingEvent}, which other plugins may
 * cancel.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookAlertSettings {

    /**
     * Returns the staff member.
     *
     * @return their UUID
     * @since 1.0.0
     */
    UUID viewer();

    /**
     * Returns whether a feed is on. The staff member only sees it if they have its permission.
     *
     * @param feed the feed
     * @return whether it is on. If they never changed it, whether {@code alerts.on-join} in {@code config.yml} contains
     *     it
     * @since 1.0.0
     */
    boolean watching(RookAlertFeed feed);

    /**
     * Turns a feed on or off, like its command.
     *
     * @param plugin the plugin that changes it
     * @param feed the feed
     * @param watching {@code true} to turn it on
     * @return {@code false} if another plugin cancelled the change
     * @since 1.0.0
     */
    boolean watching(Plugin plugin, RookAlertFeed feed, boolean watching);

    /**
     * Returns the player the staff member focuses on. They then see only that player's flags in
     * {@link RookAlertFeed#CHECKS} and {@link RookAlertFeed#VERBOSE}.
     *
     * @return the player's UUID, empty if they see the flags of every player
     * @since 1.0.0
     */
    Optional<UUID> focus();

    /**
     * Focuses on one player, see {@link #focus()}. It does not turn a feed on.
     *
     * @param plugin the plugin that changes it
     * @param player the player's UUID
     * @return {@code false} if another plugin cancelled the change
     * @since 1.0.0
     */
    boolean focus(Plugin plugin, UUID player);

    /**
     * Ends the focus, so the staff member sees the flags of every player again.
     *
     * @param plugin the plugin that changes it
     * @return {@code false} if another plugin cancelled the change
     * @since 1.0.0
     */
    boolean unfocus(Plugin plugin);

    /**
     * Returns whether test alerts are on. The staff member then sees each of their own flags immediately and not
     * combined.
     *
     * @return {@code true} if test alerts are on
     * @since 1.0.0
     */
    boolean testAlerts();

    /**
     * Turns test alerts on or off, like {@code /rook test}. While they are on, the staff member does not see their own
     * flags in {@link RookAlertFeed#CHECKS} and {@link RookAlertFeed#VERBOSE}.
     *
     * @param plugin the plugin that changes it
     * @param on {@code true} to turn them on
     * @return {@code false} if another plugin cancelled the change
     * @since 1.0.0
     */
    boolean testAlerts(Plugin plugin, boolean on);
}
