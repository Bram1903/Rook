/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording;

import ac.rook.api.RookRegistration;
import ac.rook.api.recording.RookRecordingStatus;
import ac.rook.api.recording.RookRecordings;
import ac.rook.api.recording.entry.RookRecordingEntry;
import ac.rook.api.recording.store.RookRecordingStorage;
import ac.rook.api.recording.store.RookStoredRecording;
import ac.rook.api.user.RookUser;
import ac.rook.core.recording.PluginEntry;
import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.core.recording.request.WaitingRecordings;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.core.recording.session.RecordingSession;
import ac.rook.core.recording.session.Recordings;
import ac.rook.plugin.api.recording.store.PaperRecordingStorage;
import ac.rook.plugin.api.recording.store.PaperStoredRecording;
import ac.rook.plugin.api.recording.store.PluginStore;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.api.request.PlayerAccess;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.recording.RecordingService;
import ac.rook.protocol.user.ProtocolUser;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

public final class PaperRookRecordings implements RookRecordings {

    private final Registrations registrations;
    private final RecordingService service;
    private final Recordings recordings;

    public PaperRookRecordings(Registrations registrations, RecordingService service) {
        this.registrations = registrations;
        this.service = service;
        this.recordings = service.recordings();
    }

    @Override
    public boolean start(Plugin plugin, RookUser user) {
        PlayerAccess access = PaperRookUsers.access(user);
        ProtocolUser connection = access.player().user();
        if (access.player().disconnected()
                || status(user) == RookRecordingStatus.REQUESTED
                || !service.allowed(connection)) {
            return false;
        }
        RecordingRequest request = request(plugin);
        recordings.execute(connection, session -> recordings.request(session, request, access.nanos()));
        return true;
    }

    @Override
    public boolean stop(Plugin plugin, RookUser user) {
        PlayerAccess access = PaperRookUsers.access(user);
        ProtocolUser connection = access.player().user();
        boolean recorded = status(user) != RookRecordingStatus.NOT_RECORDED;
        if (access.player().disconnected()) {
            cancelWaiting(connection);
            return recorded;
        }
        RecordingRequest request = request(plugin);
        recordings.execute(connection, session -> {
            cancelWaiting(connection);
            recordings.stop(session, request, access.nanos());
        });
        return recorded;
    }

    @Override
    public boolean note(Plugin plugin, RookUser user, String note) {
        PlayerAccess access = PaperRookUsers.access(user);
        ProtocolUser connection = access.player().user();
        String by = plugin.getName();
        recordings.execute(connection, session -> recordings.note(session, by, note, access.nanos()));
        return recordings.openOf(connection).isPresent();
    }

    @Override
    public boolean write(Plugin plugin, RookUser user, RookRecordingEntry entry) {
        PlayerAccess access = PaperRookUsers.access(user);
        ProtocolUser connection = access.player().user();
        PluginEntry written = RecordingEntries.of(plugin.getName(), entry);
        long nanos = access.nanos();
        recordings.execute(connection, session -> session.event(PluginEntry.TYPE, written, nanos));
        return recordings.openOf(connection).isPresent();
    }

    @Override
    public RookRecordingStatus status(RookUser user) {
        PlayerAccess access = PaperRookUsers.access(user);
        ProtocolUser connection = access.player().user();
        Optional<RecordingSession> open = recordings.openOf(connection);
        if (open.isPresent()) {
            return open.get().reasons().manual() ? RookRecordingStatus.REQUESTED : RookRecordingStatus.AUTOMATIC;
        }
        return recordings.waiting().waitsFor(connection.uniqueId(), connection.name(), access.nanos())
                ? RookRecordingStatus.WAITING
                : RookRecordingStatus.NOT_RECORDED;
    }

    @Override
    public RookStoredRecording save(Plugin plugin, RookStoredRecording recording, Path file, String reason)
            throws IOException {
        PluginSave save = PluginSaves.of(plugin, reason);
        return new PaperRecordingStorage(service.storage()).save(recording, file, save);
    }

    @Override
    public RookRecordingStorage storage() {
        return new PaperRecordingStorage(service.storage());
    }

    @Override
    public RookRegistration registerStorage(Plugin plugin, RookRecordingStorage storage) {
        PluginStore registered = new PluginStore(plugin.getName(), storage);
        return registrations.register(
                plugin,
                () -> service.register(plugin.getName(), registered),
                () -> service.registered().unregister(registered));
    }

    @Override
    public RookStoredRecording stored(Map<String, String> data) {
        return PaperStoredRecording.of(data);
    }

    private void cancelWaiting(ProtocolUser connection) {
        WaitingRecordings waiting = recordings.waiting();
        waiting.cancelShadow(connection.uniqueId());
        waiting.cancel(connection.name());
    }

    private static RecordingRequest request(Plugin plugin) {
        return new RecordingRequest(RecordingLabel.UNKNOWN, plugin.getName());
    }
}
