/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment;

import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.user.RookUser;
import ac.rook.core.RookLogger;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.check.punishment.PunishmentCommand;
import ac.rook.core.check.violation.Violation;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.recording.CancelledAction;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.punishment.event.PaperCheckPunishmentEvent;
import ac.rook.plugin.api.punishment.event.PaperPluginPunishmentEvent;
import ac.rook.plugin.punishment.external.RookCommands;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.text.server.ServerName;
import org.bukkit.Server;
import org.bukkit.command.CommandException;
import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.UUID;

public final class PunishmentProcessor {

    private final Plugin plugin;
    private final ServerName server;
    private final PaperRookChecks checks;
    private final EventListeners<PaperCheckPunishmentEvent> checkEvents;
    private final EventListeners<PaperPluginPunishmentEvent> pluginEvents;
    private final RookCommands commands;

    public PunishmentProcessor(
            Plugin plugin, ServerName server, PaperRookEvents events, PaperRookChecks checks, RookCommands commands) {
        this.plugin = plugin;
        this.server = server;
        this.checks = checks;
        this.checkEvents = events.listeners(PaperCheckPunishmentEvent.class);
        this.pluginEvents = events.listeners(PaperPluginPunishmentEvent.class);
        this.commands = commands;
    }

    public boolean punish(RookPlayer player, RookUser user, Violation violation, PunishmentCommand command) {
        CheckAlert alert = CheckAlert.of(
                server.get(),
                violation,
                player.mitigations()
                        .mitigates(violation.check(), player.checks().nanos()));
        String filled = Placeholders.command(command.text(), alert);
        if (!player.recording().punishes()) {
            RookLogger.LOG.info("Not punishing {}, who is being recorded as cheating: {}", violation.player(), filled);
            return false;
        }
        if (checkEvents.empty()) {
            dispatch(violation.uniqueId(), filled);
            return true;
        }
        PaperCheckPunishmentEvent event = new PaperCheckPunishmentEvent(
                user, checks.of(violation.check()), violation, alert, command.type(), filled);
        Optional<String> cancelledBy = checkEvents.cancelledBy(event);
        if (cancelledBy.isPresent()) {
            CancelledAction cancelled = new CancelledAction(
                    "punish", violation.check().configName(), command.type().name(), cancelledBy.get());
            player.recording()
                    .event(CancelledAction.TYPE, cancelled, player.checks().nanos());
            return false;
        }
        if (!event.command().equals(filled)) {
            player.recording()
                    .note("punishment-changed", event.command(), player.checks().nanos());
        }
        dispatch(violation.uniqueId(), event.command());
        return true;
    }

    // false where another plugin cancelled it
    public boolean punish(
            RookUser user, Plugin punishing, RookPluginAlert alert, CheckAlert filledFrom, PunishmentCommand command) {
        String filled = Placeholders.command(command.text(), filledFrom);
        if (pluginEvents.empty()) {
            dispatch(user.uuid(), filled);
            return true;
        }
        PaperPluginPunishmentEvent event =
                new PaperPluginPunishmentEvent(user, punishing, alert, filledFrom, command.type(), filled);
        if (pluginEvents.call(event)) {
            return false;
        }
        dispatch(user.uuid(), event.command());
        return true;
    }

    private void dispatch(UUID player, String command) {
        if (!plugin.isEnabled()) {
            return;
        }
        Server paper = plugin.getServer();
        paper.getGlobalRegionScheduler()
                .execute(
                        plugin,
                        () -> commands.run(player, () -> run(paper, PlayerSelector.fill(paper, command, player))));
    }

    // a command that fails for one player fails at each of their flags, and the server prints a whole trace for it
    private static void run(Server paper, String command) {
        try {
            paper.dispatchCommand(paper.getConsoleSender(), command);
        } catch (CommandException failed) {
            Throwable cause = failed.getCause() == null ? failed : failed.getCause();
            RookLogger.LOG.warn("Failed to run {}: {}", command, cause.getMessage());
        }
    }
}
