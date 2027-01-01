/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording;

import ac.rook.core.RookLogger;
import ac.rook.core.recording.file.codec.Codec;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.codec.DeflateCodec;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.core.recording.request.RequestOutcome;
import ac.rook.core.recording.session.RecordingSession;
import ac.rook.core.recording.session.Recordings;
import ac.rook.core.recording.writer.RecordingWriter;
import ac.rook.plugin.recording.event.RecordingEvents;
import ac.rook.plugin.recording.event.StorageEvents;
import ac.rook.plugin.recording.open.PaperRecordingFiles;
import ac.rook.plugin.recording.open.RecordingSaver;
import ac.rook.plugin.recording.open.UnsavedRecordings;
import ac.rook.plugin.recording.open.WorkFolder;
import ac.rook.plugin.recording.saved.SavedRecordings;
import ac.rook.plugin.recording.storage.RecordingStorage;
import ac.rook.plugin.recording.storage.RecordingStore;
import ac.rook.plugin.recording.storage.StorageFactory;
import ac.rook.plugin.recording.storage.StorageReload;
import ac.rook.plugin.recording.storage.shared.RegisteredStore;
import ac.rook.plugin.recording.upkeep.RecordingUpkeep;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.storage.config.StorageConfig;
import ac.rook.plugin.text.FileSize;
import ac.rook.protocol.user.ProtocolUser;
import org.bukkit.plugin.Plugin;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public record RecordingService(
        Recordings recordings,
        RecordingStorage storage,
        RecordingThread thread,
        RecordingWriter writer,
        RecordingEvents events,
        RegisteredStore registered,
        Runnable closing) {

    private static final long MAX_UNSAVED_BYTES = 1024 * FileSize.MEBIBYTE;

    public static RecordingService start(
            Services rook, StorageConfig storageConfig, StorageEvents storageEvents, RecordingEvents events) {
        Path root = rook.folder().resolve("recordings");
        Path work = storageConfig.workFolder().isEmpty() ? root : Path.of(storageConfig.workFolder());
        Codecs codecs = Codecs.ofSystem();
        RecordingReader reader = new RecordingReader(codecs);
        WorkFolder folder = new WorkFolder(work);
        List<Path> unclosed = folder.unclosed();
        RegisteredStore registered = new RegisteredStore();
        StorageFactory factory = new StorageFactory(rook.config(), reader, registered, storageEvents);
        RecordingStorage storage = factory.create(storageConfig, root, folder);
        RecordingSaver saver = new RecordingSaver(storage, reader, folder.damaged());

        UnsavedRecordings unsaved = new UnsavedRecordings(reader, MAX_UNSAVED_BYTES);
        RecordingWriter writer = RecordingWriter.start(codecs);
        RecordingThread thread = new RecordingThread();
        Recordings recordings = Recordings.register(
                rook.rookProtocol(),
                writer,
                new PaperRecordingFiles(folder.open(), saver, unsaved, rook.serverName(), thread, events),
                rook.config(),
                rook.registry());
        new RecordingUpkeep(rook.config(), folder, storage, saver).start(thread, recordings, unclosed, codecs);
        new StorageReload(storageConfig, factory, storage).listen(rook.reload());
        onFirstTick(rook.plugin(), () -> {
            storageEvents.start();
            storage.start();
        });
        if (storage.shared()) {
            warnOfNetwork(rook.serverName().get(), writer.codec());
        }
        RookLogger.LOG.debug("Recording with {}", writer.codec().name());
        return new RecordingService(recordings, storage, thread, writer, events, registered, () -> {
            unsaved.close();
            folder.close();
        });
    }

    // every plugin is enabled then
    private static void onFirstTick(Plugin plugin, Runnable task) {
        plugin.getServer().getGlobalRegionScheduler().execute(plugin, task);
    }

    // what works alone, and not among other servers
    private static void warnOfNetwork(String serverName, Codec codec) {
        if (serverName.equals("server")) {
            RookLogger.LOG.warn(
                    "server-name in config.yml is not set, so recordings do not show which server they are from");
        }
        if (codec.id() == DeflateCodec.ID) {
            RookLogger.LOG.warn(
                    "zstd is not installed, so recordings from servers that have it cannot be replayed on this server");
        }
    }

    // once for each connection, on its thread
    public void joined(ProtocolUser user) {
        recordings
                .openOf(user)
                .filter(session -> !events.starts(user, !session.reasons().manual()))
                .ifPresent(session -> recordings.discard(session, "cancelled by another plugin"));
    }

    public RequestOutcome request(RecordingSession session, RecordingRequest request, long nanos) {
        return allowed(session.user()) ? recordings.request(session, request, nanos) : RequestOutcome.CANCELLED;
    }

    // whether a recording Rook began by itself may become a requested one
    public boolean allowed(ProtocolUser user) {
        Optional<RecordingSession> automatic =
                recordings.openOf(user).filter(session -> !session.reasons().manual());
        return automatic.isEmpty() || events.starts(user, false);
    }

    // what staff see of them
    public SavedRecordings saved() {
        return new SavedRecordings(storage);
    }

    public void register(String plugin, RecordingStore store) {
        if (!registered.register(store)) {
            throw new IllegalStateException("Another plugin has already registered a recording storage");
        }
        if (storage.store() != registered) {
            RookLogger.LOG.warn(
                    "The recording storage of {} is not used, because type in storage.yml is not plugin", plugin);
        }
        storage.retryNow();
    }

    public void stop() {
        recordings.end("Rook disabled");
        close();
    }

    public void close() {
        writer.close();
        thread.close();
        storage.close();
        closing.run();
    }
}
