/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.integration;

import ac.rook.plugin.api.placeholder.PaperRookPlaceholders;
import ac.rook.plugin.player.Players;
import ac.rook.plugin.punishment.external.ExternalPunishments;
import ac.rook.plugin.punishment.external.KickListener;
import ac.rook.plugin.punishment.external.RecentPlayers;
import ac.rook.plugin.punishment.external.RookCommands;
import ac.rook.plugin.punishment.external.issuer.CommandListener;
import ac.rook.plugin.punishment.external.issuer.RunningCommand;
import ac.rook.plugin.runtime.Folia;
import ac.rook.plugin.runtime.Lifecycle;
import ac.rook.plugin.runtime.PacketClock;
import ac.rook.plugin.runtime.Services;
import org.bukkit.Server;

import java.time.Duration;
import java.util.function.IntSupplier;

// the plugins Rook works with, and the punishments they run
public final class Integrations {

    // from a ban to the kick that carries it out
    private static final Duration KICK_SPAN = Duration.ofSeconds(5);

    private Integrations() {}

    public static void start(
            Services rook, Players players, RookCommands rookCommands, PaperRookPlaceholders placeholders) {
        Lifecycle lifecycle = rook.lifecycle();
        ExternalPunishments external = new ExternalPunishments(
                rook.users(), rook.events(), rookCommands, new RecentPlayers(KICK_SPAN, PacketClock::nanos));
        listenToKicks(rook, external);
        IntegrationRunner integrations = lifecycle.listen(IntegrationRunner.standard(
                rook.plugin(),
                rook.users(),
                placeholders,
                rook.serverPlaceholders(),
                rook.serverName(),
                external,
                players));
        lifecycle.started(integrations, IntegrationRunner::stop).start();
    }

    private static void listenToKicks(Services rook, ExternalPunishments external) {
        Server server = rook.plugin().getServer();
        RunningCommand running = new RunningCommand(currentTick(server), PacketClock::nanos);
        rook.lifecycle().listen(new CommandListener(server, running));
        rook.lifecycle().listen(new KickListener(rook.plugin(), external, running));
    }

    // Folia runs the console where no region ticks, and has no current tick there
    private static IntSupplier currentTick(Server server) {
        if (!Folia.present()) {
            return server::getCurrentTick;
        }
        return () -> server.isGlobalTickThread() ? 0 : server.getCurrentTick();
    }
}
