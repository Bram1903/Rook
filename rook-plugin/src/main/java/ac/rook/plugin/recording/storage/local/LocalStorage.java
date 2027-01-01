/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.local;

import ac.rook.core.RookLogger;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.open.WorkFolder;
import ac.rook.plugin.recording.storage.RecordingStorage;
import ac.rook.plugin.recording.storage.RecordingStore;
import ac.rook.plugin.recording.storage.SavedListener;
import ac.rook.plugin.recording.storage.StorageListener;
import ac.rook.plugin.recording.storage.layout.ObjectRecordingStore;
import ac.rook.plugin.recording.storage.layout.file.RecordingKeys;
import ac.rook.plugin.recording.storage.shared.copy.LocalCopies;
import ac.rook.plugin.storage.object.folder.FolderObjects;
import ac.rook.plugin.text.FileSize;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

// the recordings in the folder of this server, which are deleted by their age and their size
public final class LocalStorage implements RecordingStorage {

    private final Path root;
    private final WorkFolder work;
    private final ConfigHolder config;
    private final RecordingReader reader;
    private final StorageListener listener;
    private final LocalCopies copies;
    private final FolderObjects objects;
    private final ObjectRecordingStore store;
    private final SizeLimit limit = new SizeLimit();

    public LocalStorage(
            Path root, WorkFolder work, ConfigHolder config, RecordingReader reader, StorageListener listener) {
        this.root = root;
        this.work = work;
        this.config = config;
        this.reader = reader;
        this.listener = listener;
        this.copies = new LocalCopies(work.path());
        this.objects = new FolderObjects(root);
        this.store = new ObjectRecordingStore(objects, reader);
    }

    @Override
    public boolean shared() {
        return false;
    }

    @Override
    public RecordingStore store() {
        return store;
    }

    @Override
    public void save(RecordingDetails details, Path file, SavedListener saved) throws IOException {
        RecordingId recording = details.id();
        store.move(details, file);
        RookLogger.LOG.info("Saved recording {}", RecordingKeys.file(recording));
        saved.saved(details, path(recording));
        if (!recording.manual()) {
            limit.add(recording, details.bytes());
            delete(limit.removeOverLimits(recording, maxBytes(), this::exists));
        }
        listener.stored(details);
    }

    @Override
    public void add(RecordingDetails details, Path file) throws IOException {
        boolean counted = exists(details.id());
        store.save(details, file);
        if (!counted && !details.manual()) {
            limit.add(details.id(), details.bytes());
        }
    }

    @Override
    public void saveEarlier(RecordingDetails details, Path file) throws IOException {
        store.move(details, file);
        RookLogger.LOG.info("Saved recording {}", RecordingKeys.file(details.id()));
        listener.stored(details);
    }

    @Override
    public void resume() throws IOException {
        new OldLayout(root, reader, store).move();
        for (RecordingId recording : copies.waiting()) {
            moveWaiting(recording);
        }
        store.listAutomatic(limit::add);
    }

    @Override
    public Optional<Path> file(RecordingDetails recording) {
        return copy(recording);
    }

    @Override
    public Optional<Path> copy(RecordingDetails recording) {
        return Optional.of(path(recording.id())).filter(Files::exists);
    }

    @Override
    public void delete(RecordingDetails recording) throws IOException {
        store.delete(recording);
    }

    @Override
    public void deleteSent(Path file) throws IOException {
        Optional<RecordingId> recording = RecordingKeys.recording(objects.key(file));
        if (recording.isPresent()) {
            store.delete(recording.get());
        }
    }

    @Override
    public void checkLimits() {
        delete(limit.removeOverLimit(maxBytes(), this::exists));
    }

    @Override
    public void cleanUp(Instant now) throws IOException {
        copies.deleteUnused(now);
        store.cleanUp(now, config.current().recordings().deleteAfterDays());
    }

    @Override
    public void close() {}

    // what another storage never got, before storage.yml was changed to this one
    private void moveWaiting(RecordingId recording) {
        Path file = copies.upload(recording);
        try {
            store.move(RecordingDetails.of(recording, Files.size(file), reader.ends(file)), file);
        } catch (IOException | RuntimeException failure) {
            work.damaged().add(file, failure.toString(), Instant.now());
        }
    }

    private void delete(List<RecordingId> recordings) {
        for (RecordingId recording : recordings) {
            String name = recording.name().text();
            try {
                store.delete(recording);
                RookLogger.LOG.info("Deleted recording {}", name);
            } catch (IOException failure) {
                RookLogger.LOG.warn("Failed to delete recording {}: {}", name, failure.toString());
            }
        }
    }

    private long maxBytes() {
        int mebibytes = config.current().recordings().maxMebibytes();
        return mebibytes == 0 ? Long.MAX_VALUE : mebibytes * FileSize.MEBIBYTE;
    }

    private boolean exists(RecordingId recording) {
        return Files.exists(path(recording));
    }

    private Path path(RecordingId recording) {
        return objects.path(RecordingKeys.file(recording));
    }
}
