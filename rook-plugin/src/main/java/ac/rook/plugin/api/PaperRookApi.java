/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api;

import ac.rook.api.RookApi;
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
import ac.rook.core.BuildInfo;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.api.version.PaperRookBuild;
import ac.rook.plugin.text.server.ServerName;
import org.bukkit.plugin.Plugin;

public record PaperRookApi(
        RookBuild build,
        RookVersion apiVersion,
        ServerName server,
        RookChecks checks,
        RookEvents events,
        RookUsers users,
        RookAlerts alerts,
        RookPunishments punishments,
        RookRecordings recordings,
        RookReplays replays,
        RookSubcommands subcommands,
        RookPlaceholders placeholders,
        RookPings pings,
        RookSettings settings,
        Registrations registrations)
        implements RookApi {

    public PaperRookApi(
            Registrations registrations,
            ServerName server,
            RookChecks checks,
            RookEvents events,
            RookUsers users,
            RookAlerts alerts,
            RookPunishments punishments,
            RookRecordings recordings,
            RookReplays replays,
            RookSubcommands subcommands,
            RookPlaceholders placeholders,
            RookPings pings,
            RookSettings settings) {
        this(
                PaperRookBuild.current(),
                RookVersion.of(BuildInfo.API_VERSION),
                server,
                checks,
                events,
                users,
                alerts,
                punishments,
                recordings,
                replays,
                subcommands,
                placeholders,
                pings,
                settings,
                registrations);
    }

    @Override
    public String serverName() {
        return server.get();
    }

    @Override
    public void unregisterAll(Plugin plugin) {
        registrations.disabled(plugin);
    }
}
