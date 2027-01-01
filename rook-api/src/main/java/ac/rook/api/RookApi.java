/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api;

import ac.rook.api.alert.RookAlerts;
import ac.rook.api.check.RookChecks;
import ac.rook.api.command.RookSubcommands;
import ac.rook.api.event.RookEvents;
import ac.rook.api.ping.RookPings;
import ac.rook.api.placeholder.RookPlaceholders;
import ac.rook.api.punishment.RookPunishments;
import ac.rook.api.recording.RookRecordings;
import ac.rook.api.replay.RookReplays;
import ac.rook.api.setting.RookSettings;
import ac.rook.api.user.RookUsers;
import ac.rook.api.version.RookBuild;
import ac.rook.api.version.RookVersion;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

/**
 * Rook's API, returned by {@link Rook#get()}.
 *
 * <p>Every method is safe from any thread and always returns the same service.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookApi {

    /**
     * Returns the version and commit of the running Rook.
     *
     * @return Rook's build
     * @since 1.0.0
     */
    RookBuild build();

    /**
     * Returns the version of the API. It is separate from the version of Rook.
     *
     * @return the API's version
     * @since 1.0.0
     */
    RookVersion apiVersion();

    /**
     * Returns the name of this server in alerts and recordings.
     *
     * @return {@code server-name} in {@code config.yml}, with its placeholders replaced
     * @since 1.0.0
     */
    String serverName();

    /**
     * Returns the players Rook tracks.
     *
     * @return the users
     * @since 1.0.0
     */
    RookUsers users();

    /**
     * Returns the checks Rook runs.
     *
     * @return the checks
     * @since 1.0.0
     */
    RookChecks checks();

    /**
     * Returns the events, to register listeners.
     *
     * @return the events
     * @since 1.0.0
     */
    RookEvents events();

    /**
     * Returns the alerts, to send one or to change who sees them.
     *
     * @return the alerts
     * @since 1.0.0
     */
    RookAlerts alerts();

    /**
     * Returns the punishments, to punish a player.
     *
     * @return the punishments
     * @since 1.0.0
     */
    RookPunishments punishments();

    /**
     * Returns the recordings, to record a player or find a recording.
     *
     * @return the recordings
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    RookRecordings recordings();

    /**
     * Returns the replays, to start one or see who is watching.
     *
     * @return the replays
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    RookReplays replays();

    /**
     * Returns the settings, to read or override them.
     *
     * @return the settings
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    RookSettings settings();

    /**
     * Returns the {@code %rk_name%} placeholders, to read or add one.
     *
     * @return the placeholders
     * @since 1.0.0
     */
    RookPlaceholders placeholders();

    /**
     * Returns the subcommands of {@code /rook}, to register one.
     *
     * @return the subcommands
     * @since 1.0.0
     */
    RookSubcommands subcommands();

    /**
     * Returns the ids of the pings Rook sends, to read or reserve them.
     *
     * @return the pings
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    RookPings pings();

    /**
     * Closes every {@link RookRegistration} of a plugin. This also happens when the plugin is disabled. Exemptions and
     * mitigations it started stay active.
     *
     * @param plugin the plugin
     * @since 1.0.0
     */
    void unregisterAll(Plugin plugin);
}
