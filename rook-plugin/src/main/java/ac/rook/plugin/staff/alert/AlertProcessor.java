/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert;

import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.user.RookUser;
import ac.rook.core.alert.Alert;
import ac.rook.core.alert.AlertKind;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.alert.ConnectionAlert;
import ac.rook.core.alert.MitigationAlert;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.violation.FlagGroup;
import ac.rook.core.check.violation.Violation;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.limit.AppliedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.api.alert.event.PaperCheckAlertEvent;
import ac.rook.plugin.api.alert.event.PaperConnectionAlertEvent;
import ac.rook.plugin.api.alert.event.PaperMitigationAlertEvent;
import ac.rook.plugin.api.alert.event.PaperPluginAlertEvent;
import ac.rook.plugin.api.alert.event.PaperVerboseAlertEvent;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.staff.alert.combine.AsyncDelay;
import ac.rook.plugin.staff.alert.combine.IntervalBuffer;
import ac.rook.plugin.staff.alert.send.AlertFormat;
import ac.rook.plugin.staff.alert.send.AlertSender;
import ac.rook.plugin.staff.alert.send.ChatAlertSender;
import ac.rook.plugin.staff.alert.send.ConsoleAlertSender;
import ac.rook.plugin.staff.alert.shown.ShownMessage;
import ac.rook.plugin.staff.alert.shown.Snapshots;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.alert.viewer.OnlineViewers;
import ac.rook.plugin.text.server.ServerName;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public final class AlertProcessor implements Listener {

    private final ConfigHolder config;
    private final ServerName server;
    private final PaperRookChecks checks;
    private final EventListeners<PaperCheckAlertEvent> checkEvents;
    private final EventListeners<PaperVerboseAlertEvent> verboseEvents;
    private final EventListeners<PaperPluginAlertEvent> pluginEvents;
    private final EventListeners<PaperMitigationAlertEvent> mitigationEvents;
    private final EventListeners<PaperConnectionAlertEvent> connectionEvents;
    private final AlertViewers viewers;
    private final AlertFormat format;
    private final List<AlertSender> senders;
    private final AsyncDelay delay;
    private final IntervalBuffer<QueuedAlert> buffer;

    public AlertProcessor(
            Plugin plugin,
            ConfigHolder config,
            ServerName server,
            PaperRookEvents events,
            PaperRookChecks checks,
            AlertViewers viewers,
            List<AlertSender> senders) {
        this.config = config;
        this.server = server;
        this.checks = checks;
        this.checkEvents = events.listeners(PaperCheckAlertEvent.class);
        this.verboseEvents = events.listeners(PaperVerboseAlertEvent.class);
        this.pluginEvents = events.listeners(PaperPluginAlertEvent.class);
        this.mitigationEvents = events.listeners(PaperMitigationAlertEvent.class);
        this.connectionEvents = events.listeners(PaperConnectionAlertEvent.class);
        this.viewers = viewers;
        this.format = new AlertFormat(config);
        this.senders = List.copyOf(senders);
        this.delay = new AsyncDelay(plugin);
        this.buffer = new IntervalBuffer<>((before, latest) -> latest.after(before), this::send, delay);
    }

    public static AlertProcessor toChatAndConsole(
            Plugin plugin,
            ConfigHolder config,
            ServerName server,
            PaperRookEvents events,
            PaperRookChecks checks,
            OnlineViewers online) {
        AlertFormat format = new AlertFormat(config);
        List<AlertSender> senders =
                List.of(new ChatAlertSender(online, format), new ConsoleAlertSender(config, format));
        return new AlertProcessor(plugin, config, server, events, checks, online.viewers(), senders);
    }

    public void flag(Supplier<RookUser> user, RookPlayer player, Violation violation) {
        boolean test = viewers.tests().on(violation.uniqueId());
        boolean verbose = verbose();
        if (!test && !verbose) {
            return;
        }
        CheckAlert alert = CheckAlert.of(server.get(), violation, mitigates(player, violation));
        if (test) {
            sendTest(alert);
        }
        if (verbose) {
            RookUser flagged = user.get();
            delay.accept(() -> sendVerbose(flagged, violation, alert), 0);
        }
    }

    private void sendVerbose(RookUser user, Violation violation, CheckAlert alert) {
        boolean cancelled = !verboseEvents.empty()
                && verboseEvents.call(new PaperVerboseAlertEvent(user, checks.of(violation.check()), violation, alert));
        if (!cancelled) {
            senders.forEach(sender -> sender.sendVerbose(alert));
        }
    }

    private boolean verbose() {
        return !verboseEvents.empty()
                || viewers.verbose().onForAny()
                || config.current().alerts().console().contains(AlertKind.VERBOSE);
    }

    private static boolean mitigates(RookPlayer player, Violation violation) {
        return player.mitigations().mitigates(violation.check(), player.checks().nanos());
    }

    public void alert(RookUser user, RookPlayer player, Violation violation, FlagGroup group) {
        CheckAlert alert = CheckAlert.of(server.get(), violation, group, mitigates(player, violation));
        add(new QueuedAlert(alert, new AlertSource.Check(user, violation)));
    }

    public void alert(RookUser user, AppliedLimit applied) {
        add(new QueuedAlert(new ConnectionAlert(server.get(), applied, 1), new AlertSource.Applied(user)));
    }

    public void alert(RookUser user, RookPlayer player, CheckInfo check, Mitigation mitigation) {
        MitigationAlert alert = MitigationAlert.of(server.get(), player, check, mitigation);
        add(new QueuedAlert(alert, new AlertSource.Applied(user)));
    }

    public void alert(RookUser user, CheckAlert alert, Plugin plugin, RookPluginAlert sent) {
        if (viewers.tests().on(alert.uniqueId())) {
            sendTest(alert);
        }
        add(new QueuedAlert(alert, new AlertSource.External(user, plugin, sent)));
    }

    public void show(RookAlertSnapshot alert) {
        String here = server.get();
        show(new ShownMessage(
                Snapshots.kind(alert.feed()),
                alert.player(),
                () -> format.chat(alert, here),
                () -> format.console(alert, here)));
    }

    public void show(ShownMessage message) {
        delay.accept(() -> senders.forEach(sender -> sender.show(message)), 0);
    }

    public Component message(RookAlertSnapshot alert) {
        return format.chat(alert, server.get());
    }

    public void flush() {
        buffer.flush();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        delay.accept(() -> buffer.flush(queued -> queued.alert().uniqueId().equals(player)), 0);
    }

    private void sendTest(CheckAlert alert) {
        delay.accept(() -> senders.forEach(sender -> sender.sendTest(alert)), 0);
    }

    private void add(QueuedAlert alert) {
        buffer.add(alert.alert().combineKey(), alert, config.current().alerts().combineSeconds() * 1_000);
    }

    private void send(QueuedAlert sending) {
        if (!cancelled(sending)) {
            send(sending.alert());
        }
    }

    private boolean cancelled(QueuedAlert sending) {
        return switch (sending.source()) {
            case AlertSource.Check(RookUser user, Violation violation) ->
                !checkEvents.empty()
                        && checkEvents.call(
                                new PaperCheckAlertEvent(user, checks, violation, (CheckAlert) sending.alert()));
            case AlertSource.External(RookUser user, Plugin plugin, RookPluginAlert sent) ->
                !pluginEvents.empty()
                        && pluginEvents.call(
                                new PaperPluginAlertEvent(user, plugin, sent, (CheckAlert) sending.alert()));
            case AlertSource.Applied(RookUser user) -> cancelled(user, sending.alert());
        };
    }

    private boolean cancelled(RookUser user, Alert applied) {
        return switch (applied) {
            case MitigationAlert alert ->
                !mitigationEvents.empty()
                        && mitigationEvents.call(new PaperMitigationAlertEvent(user, checks.of(alert.check()), alert));
            case ConnectionAlert alert ->
                !connectionEvents.empty() && connectionEvents.call(new PaperConnectionAlertEvent(user, alert));
            case CheckAlert _ -> false;
        };
    }

    private void send(Alert alert) {
        senders.forEach(sender -> sender.send(alert));
    }
}
