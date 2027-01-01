/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player;

import ac.rook.core.RookCore;
import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.mitigation.MitigatedPlayers;
import ac.rook.plugin.mitigation.PaperMitigationActions;
import ac.rook.plugin.mitigation.PaperMitigationListener;
import ac.rook.plugin.mitigation.listener.MitigationListeners;
import ac.rook.plugin.mitigation.setback.ServerTeleports;
import ac.rook.plugin.player.bypass.BypassNodes;
import ac.rook.plugin.player.bypass.BypassPermissions;
import ac.rook.plugin.player.bypass.FoliaWorldChanges;
import ac.rook.plugin.player.hide.HiddenHealth;
import ac.rook.plugin.player.tick.TickDispatcher;
import ac.rook.plugin.player.tick.TickListener;
import ac.rook.plugin.player.violation.MarlowNotice;
import ac.rook.plugin.player.violation.PaperViolationListener;
import ac.rook.plugin.punishment.ModDisconnect;
import ac.rook.plugin.punishment.PunishmentProcessor;
import ac.rook.plugin.recording.RecordingQuitListener;
import ac.rook.plugin.recording.RecordingService;
import ac.rook.plugin.runtime.Folia;
import ac.rook.plugin.runtime.Lifecycle;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.staff.alert.AlertProcessor;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.pipeline.Position;
import org.bukkit.Bukkit;

// the players Rook checks, and what connects them to the server
public record Players(OnlinePlayers online, BypassPermissions bypass, HiddenHealth hiddenHealth) {

    public static Players start(
            Services rook, RecordingService recordings, AlertProcessor alerts, PunishmentProcessor punishments) {
        Lifecycle lifecycle = rook.lifecycle();
        ServerTeleports teleports = lifecycle.listen(new ServerTeleports());
        Attachment<RookPlayer> players = RookCore.start(
                rook.rookProtocol(),
                rook.registry(),
                rook.config(),
                new RookCore.Platform(
                        recordings.recordings(),
                        violations(rook, alerts, punishments),
                        new PaperMitigationListener(rook.events(), rook.checks(), rook.users(), alerts),
                        new PaperMitigationActions(rook.plugin(), rook.rookProtocol(), rook.users(), teleports),
                        rook.pingIds()),
                RookCore.loadReleases(rook.rookProtocol()));
        OnlinePlayers online = new OnlinePlayers(players);
        lifecycle.listen(new TickListener(TickDispatcher.forServer(rook.rookProtocol(), players, teleports)));
        MitigationListeners.of(rook.plugin(), new MitigatedPlayers(online, rook.rookProtocol()))
                .forEach(lifecycle::listen);
        lifecycle.listen(new RecordingQuitListener(recordings.recordings().waiting()));
        BypassPermissions bypass = lifecycle.listen(bypass(rook, online));
        if (Folia.present()) {
            lifecycle.listen(new FoliaWorldChanges(bypass));
        }
        rook.reload().listen((_, _) -> bypass.refresh());
        UnsupportedClients.register(rook.rookProtocol(), rook.config(), Bukkit.getMinecraftVersion());
        rook.users().track(players, recordings::joined);
        HiddenHealth hiddenHealth = new HiddenHealth(players, rook.config());
        rook.rookProtocol().events(Position.CLIENT).register(hiddenHealth);
        return new Players(online, bypass, hiddenHealth);
    }

    private static PaperViolationListener violations(
            Services rook, AlertProcessor alerts, PunishmentProcessor punishments) {
        return new PaperViolationListener(
                rook.events(),
                rook.checks(),
                rook.users(),
                alerts,
                punishments,
                new ModDisconnect(rook.plugin(), rook.config()),
                new MarlowNotice(rook.plugin(), rook.config()));
    }

    private static BypassPermissions bypass(Services rook, OnlinePlayers online) {
        return new BypassPermissions(
                rook.plugin(),
                rook.config(),
                new BypassNodes(rook.registry()),
                online::change,
                (player, exemption) ->
                        PaperRookUsers.exemptions(rook.users().of(player)).announce(exemption));
    }
}
