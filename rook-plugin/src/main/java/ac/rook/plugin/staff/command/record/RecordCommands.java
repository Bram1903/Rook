/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.record;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.recording.session.Recordings;
import ac.rook.plugin.recording.RecordingService;
import ac.rook.plugin.recording.export.StaffExports;
import ac.rook.plugin.recording.request.RecordingRequests;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.record.request.CancelCommand;
import ac.rook.plugin.staff.command.record.request.NoteCommand;
import ac.rook.plugin.staff.command.record.request.ShadowCommand;
import ac.rook.plugin.staff.command.record.request.StartCommand;
import ac.rook.plugin.staff.command.record.request.StopCommand;
import ac.rook.plugin.staff.command.record.status.ListCommand;
import ac.rook.plugin.staff.command.record.status.StatusCommand;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

public final class RecordCommands {

    private RecordCommands() {}

    public static List<RegisteredCommand> of(
            ConfigHolder config,
            RecordingRequests requests,
            RecordingService service,
            StaffExports exports,
            Supplier<List<String>> names) {
        Recordings recordings = service.recordings();
        // one after another, or repeating the command floods the storage
        Executor reads = Executors.newSingleThreadExecutor(
                Thread.ofVirtual().name("Rook Recording List").factory());
        return List.of(
                new RegisteredCommand(StartCommand.INFO, new StartCommand(requests)),
                new RegisteredCommand(ShadowCommand.INFO, new ShadowCommand(requests)),
                new RegisteredCommand(StopCommand.INFO, new StopCommand(requests)),
                new RegisteredCommand(CancelCommand.INFO, new CancelCommand(requests)),
                new RegisteredCommand(NoteCommand.INFO, new NoteCommand(requests)),
                new RegisteredCommand(StatusCommand.INFO, new StatusCommand(recordings, service.storage(), config)),
                new RegisteredCommand(ListCommand.INFO, new ListCommand(recordings, config, service.saved(), reads)),
                ExportCommand.registered(exports, names));
    }
}
