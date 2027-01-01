/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert;

import ac.rook.api.alert.setting.RookAlertSettings;
import ac.rook.api.user.RookUser;
import net.kyori.adventure.text.Component;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.Set;
import java.util.UUID;

/**
 * Sends alerts, and controls which alerts staff see.
 *
 * <p>Safe from any thread.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookAlerts {

    /**
     * Returns the alert settings of a staff member. {@link RookUser#alertSettings()} returns the same for a player who
     * is online.
     *
     * @param viewer the UUID of the staff member, who may be offline
     * @return the settings
     * @since 1.0.0
     */
    RookAlertSettings settings(UUID viewer);

    /**
     * Lists the online players who have a feed on and have its permission.
     *
     * @param feed the feed
     * @return an immutable snapshot of their UUIDs
     * @since 1.0.0
     */
    Set<UUID> viewers(RookAlertFeed feed);

    /**
     * Lists the players who see alerts about a player: the {@link #viewers(RookAlertFeed)} of the feed, except those
     * who focus on someone else. Use it to show alerts in another way, such as in an action bar.
     *
     * @param feed the feed
     * @param player the UUID of the player
     * @return an immutable snapshot of their UUIDs
     * @since 1.0.0
     */
    Set<UUID> viewers(RookAlertFeed feed, UUID player);

    /**
     * Formats an alert with {@code messages.yml}, including its hover.
     *
     * @param alert the alert
     * @return the message as {@link #show(RookAlertSnapshot)} sends it
     * @since 1.0.0
     */
    Component message(RookAlertSnapshot alert);

    /**
     * Sends an alert to staff who have {@link RookAlertFeed#CHECKS} on. It is formatted with {@code messages.yml} and
     * combined with other alerts of the same name and reason, like the alert of a check.
     *
     * <p>Returns immediately. Raises a {@link ac.rook.api.alert.event.RookPluginAlertEvent}, which other plugins may
     * cancel.
     *
     * @param plugin the plugin that sends it
     * @param user the player it is about, who may be offline
     * @param alert the alert
     * @since 1.0.0
     */
    void send(Plugin plugin, RookUser user, RookPluginAlert alert);

    /**
     * Shows an alert from another server, or one a plugin changed. Staff who have its feed on see it, and the console
     * if {@code alerts.console} contains the feed. The name of the server is added if the alert is from another one.
     *
     * <p>Returns immediately. Does not raise a {@link ac.rook.api.alert.event.RookAlertEvent}, so a plugin that
     * forwards alerts between servers does not forward them twice. Staff who have both {@link RookAlertFeed#CHECKS} and
     * {@link RookAlertFeed#VERBOSE} on see the alerts of both.
     *
     * @param alert the alert
     * @since 1.0.0
     */
    void show(RookAlertSnapshot alert);

    /**
     * Shows a message to the same staff as {@link #show(RookAlertSnapshot)}.
     *
     * @param feed the feed
     * @param player the unique id of the player it is about
     * @param message the message
     * @since 1.0.0
     */
    void show(RookAlertFeed feed, UUID player, Component message);
}
