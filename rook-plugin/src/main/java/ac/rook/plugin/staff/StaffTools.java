/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.write.RecordingCopy;
import ac.rook.plugin.diagnostics.lag.DebugLag;
import ac.rook.plugin.diagnostics.monitor.Monitor;
import ac.rook.plugin.player.OnlinePlayers;
import ac.rook.plugin.recording.RecordingService;
import ac.rook.plugin.recording.export.RecordingExports;
import ac.rook.plugin.recording.export.StaffExports;
import ac.rook.plugin.recording.export.TfLink;
import ac.rook.plugin.recording.request.RecordingRequests;
import ac.rook.plugin.recording.saved.SavedRecordings;
import ac.rook.plugin.replay.Replays;
import ac.rook.plugin.runtime.Lifecycle;
import ac.rook.plugin.runtime.PacketClock;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.command.CommandRegistry;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.alerts.AlertCommands;
import ac.rook.plugin.staff.command.brigadier.BrigadierCommands;
import ac.rook.plugin.staff.command.debug.DebugCommands;
import ac.rook.plugin.staff.command.gui.GuiCommands;
import ac.rook.plugin.staff.command.info.HelpCommand;
import ac.rook.plugin.staff.command.info.InfoCommands;
import ac.rook.plugin.staff.command.record.RecordCommands;
import ac.rook.plugin.staff.command.replay.ReplayCommands;
import ac.rook.plugin.staff.command.server.ServerCommands;
import ac.rook.plugin.staff.gui.home.RookGuis;
import ac.rook.plugin.staff.gui.open.GuiRunner;
import ac.rook.plugin.staff.gui.recordings.RecordingActions;
import ac.rook.plugin.update.AvailableUpdate;
import ac.rook.plugin.webhook.WebhookRunner;
import org.bukkit.Server;

import java.nio.file.Path;

// the GUIs and the commands
public final class StaffTools {

    private StaffTools() {}

    public static CommandRegistry start(
            Services rook,
            GuiRunner guis,
            OnlinePlayers online,
            RecordingService recordings,
            WebhookRunner webhooks,
            Replays replays,
            AvailableUpdate update) {
        Lifecycle lifecycle = rook.lifecycle();
        AlertViewers viewers = rook.alertViewers();
        Server server = rook.plugin().getServer();
        RecordingRequests requests = new RecordingRequests(rook.plugin(), recordings, rook.config());
        SavedRecordings saved = recordings.saved();
        Path exported = rook.folder().resolve("exports");
        StaffExports exports = new StaffExports(
                rook.config(),
                saved,
                new RecordingExports(saved, new RecordingCopy(Codecs.ofSystem()), exported),
                new TfLink());
        RookGuis rookGuis = new RookGuis(
                rook.users(),
                viewers,
                requests,
                new RecordingActions(saved, exports, replays::watch),
                update,
                server,
                PacketClock::nanos);
        Monitor monitor =
                lifecycle.started(Monitor.start(rook.rookProtocol(), rook.users(), recordings), Monitor::stop);
        DebugLag lag = lifecycle.started(
                DebugLag.onPaper(), started -> server.getOnlinePlayers().forEach(started::remove));
        ConfigHolder config = rook.config();
        CommandRegistry commands = CommandRegistry.of(
                GuiCommands.of(guis, rookGuis),
                AlertCommands.of(config, viewers, rook.users()),
                InfoCommands.of(config, online, rook.users()),
                ServerCommands.of(config, rook.reload(), webhooks),
                RecordCommands.of(config, requests, recordings, exports, replays.names()::suggestions),
                ReplayCommands.of(config, replays, viewers),
                DebugCommands.of(config, lag, monitor));
        commands.add(new RegisteredCommand(HelpCommand.INFO, new HelpCommand(config, commands, update)));
        new BrigadierCommands(commands, rook.config(), server, PacketClock::nanos).register(rook.plugin());
        return commands;
    }
}
