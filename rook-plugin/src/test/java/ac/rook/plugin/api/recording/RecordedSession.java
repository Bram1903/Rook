/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.read.RecordingEnds;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.core.recording.save.RecordingFiles;
import ac.rook.core.recording.session.Recordings;
import ac.rook.core.recording.writer.RecordingWriter;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.recording.file.SavedRecording;
import ac.rook.plugin.recording.RecordingService;
import ac.rook.plugin.recording.RecordingThread;
import ac.rook.plugin.recording.event.RecordingEvents;
import ac.rook.plugin.recording.open.WorkFolder;
import ac.rook.plugin.recording.storage.TestStorageListener;
import ac.rook.plugin.recording.storage.shared.RegisteredStore;
import ac.rook.plugin.recording.storage.shared.SharedStorage;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.packet.codec.PacketCodec;
import ac.rook.protocol.user.ProtocolUser;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

public final class RecordedSession implements RecordingFiles {

    private final Path folder;
    private final List<ClosedRecording> closed = new CopyOnWriteArrayList<>();
    private final CompletableFuture<Path> written = new CompletableFuture<>();
    private PacketCodec codec;
    private RecordingEvents events;

    public RecordedSession(Path folder) {
        this.folder = folder;
    }

    public RecordingService service(
            RookProtocol rookProtocol, ConfigHolder config, CheckRegistry registry, RecordingEvents events) {
        codec = rookProtocol.codec();
        this.events = events;
        RecordingWriter writer = RecordingWriter.start(new Codecs(Optional.empty()));
        RegisteredStore registered = new RegisteredStore();
        SharedStorage storage = new SharedStorage(
                new WorkFolder(folder),
                registered,
                config,
                new RecordingReader(new Codecs(Optional.empty())),
                new TestStorageListener());
        return new RecordingService(
                Recordings.register(rookProtocol, writer, this, config, registry),
                storage,
                new RecordingThread(),
                writer,
                events,
                registered,
                () -> {});
    }

    public List<ClosedRecording> closed() {
        return closed;
    }

    // its first and its last record, once its file is complete
    public RecordingEnds ends() throws IOException {
        Path file = written.orTimeout(10, TimeUnit.SECONDS).join();
        return new RecordingReader(new Codecs(Optional.empty())).ends(file);
    }

    // the recording as a replay reads it, once its file is complete
    public RecordingSource source() throws IOException {
        Path file = written.orTimeout(10, TimeUnit.SECONDS).join();
        return SavedRecording.open(file, new RecordingReader(new Codecs(Optional.empty())), codec);
    }

    @Override
    public Start start(ProtocolUser user) {
        return new Start(folder.resolve(user.name() + ".rook"), 0, new LinkedHashMap<>());
    }

    @Override
    public Optional<PluginSave> pluginSave(ProtocolUser user) {
        return events.pluginSave(user);
    }

    @Override
    public void ended(ProtocolUser user) {
        events.ended(user);
    }

    @Override
    public Runnable end(ProtocolUser user, ClosedRecording recording) {
        closed.add(recording);
        return () -> written.complete(recording.path());
    }
}
