/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.shared;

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
import ac.rook.plugin.recording.storage.layout.file.RecordingKeys;
import ac.rook.plugin.recording.storage.shared.copy.Downloads;
import ac.rook.plugin.recording.storage.shared.copy.LocalCopies;
import ac.rook.plugin.storage.object.Sha256;
import ac.rook.plugin.storage.upload.UploadQueue;
import ac.rook.plugin.storage.upload.UploadStatus;
import ac.rook.plugin.text.FileSize;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

// the recordings of a whole network. Those of this server wait on its disk until the storage has them
public final class SharedStorage implements RecordingStorage {

    private static final Duration STOP_TIMEOUT = Duration.ofSeconds(15);

    private final WorkFolder work;
    private final ConfigHolder config;
    private final LocalCopies copies;
    private final Downloads downloads;
    private final Uploader uploader;
    private final UploadQueue queue;
    private volatile RecordingStore store;

    public SharedStorage(
            WorkFolder work,
            RecordingStore store,
            ConfigHolder config,
            RecordingReader reader,
            StorageListener listener) {
        this.work = work;
        this.config = config;
        this.copies = new LocalCopies(work.path());
        this.downloads = new Downloads(copies);
        this.uploader = new Uploader(this::store, copies, reader, work.damaged(), listener);
        this.queue = new UploadQueue(listener);
        this.store = store;
    }

    @Override
    public boolean shared() {
        return true;
    }

    @Override
    public RecordingStore store() {
        return store;
    }

    @Override
    public void use(RecordingStore replacement) {
        store = replacement;
        retryNow();
    }

    @Override
    public void save(RecordingDetails details, Path file, SavedListener saved) throws IOException {
        RecordingDetails checked = details.withSha256(Sha256.of(file));
        saved.saved(details, addCopy(details, file));
        queue.add(uploader.of(checked));
        deleteAboveLimit();
    }

    @Override
    public void add(RecordingDetails details, Path file) throws IOException {
        store.save(details.withSha256(Sha256.of(file)), file);
    }

    @Override
    public void saveEarlier(RecordingDetails details, Path file) throws IOException {
        addCopy(details, file);
    }

    @Override
    public void resume() throws IOException {
        int days = config.current().recordings().deleteAfterDays();
        Instant oldest = days == 0 ? Instant.MIN : Instant.now().minus(Duration.ofDays(days));
        for (RecordingId recording : copies.waiting()) {
            if (!recording.manual() && recording.name().start().isBefore(oldest)) {
                copies.delete(recording);
            } else {
                queue.add(uploader.ofEarlier(recording));
            }
        }
        for (RecordingId recording : copies.unreported()) {
            uploader.reportEarlier(recording);
        }
    }

    // a plugin that stores them registers only as it is enabled
    @Override
    public void start() {
        queue.start();
    }

    @Override
    public void retryNow() {
        queue.retryNow();
    }

    @Override
    public Optional<UploadStatus> uploads() {
        return Optional.of(queue.status());
    }

    @Override
    public Optional<Path> copy(RecordingDetails recording) {
        return copies.find(recording.id());
    }

    @Override
    public Optional<Path> file(RecordingDetails recording) throws IOException {
        Optional<Path> file = downloads.file(recording, store);
        deleteAboveLimit();
        return file;
    }

    // a copy on another server goes once nobody watched it for days
    @Override
    public void delete(RecordingDetails recording) throws IOException {
        uploader.delete(recording.id());
        store.delete(recording);
        copies.delete(recording.id());
    }

    // the storage is for every server, and its files are not of the webhook of this one
    @Override
    public void deleteSent(Path file) {}

    @Override
    public void cleanUp(Instant now) throws IOException {
        copies.deleteUnused(now);
        store.cleanUp(now, config.current().recordings().deleteAfterDays());
    }

    @Override
    public void close() {
        try {
            queue.finish(STOP_TIMEOUT);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        int left = queue.status().waiting();
        if (left > 0) {
            RookLogger.LOG.warn("{} recordings are not stored yet and will be stored after the next start", left);
        }
    }

    private Path addCopy(RecordingDetails details, Path file) throws IOException {
        Path added = copies.add(details.id(), file);
        RookLogger.LOG.info("Saved recording {}", RecordingKeys.file(details.id()));
        return added;
    }

    // never fails what was saved or downloaded just before
    private void deleteAboveLimit() {
        int mebibytes = config.current().recordings().maxMebibytes();
        if (mebibytes == 0 || !work.exclusive()) {
            return;
        }
        try {
            for (RecordingId deleted : copies.deleteAbove(mebibytes * FileSize.MEBIBYTE, Instant.now())) {
                RookLogger.LOG.warn(
                        "Deleted recording {} before it was stored: max-size-mb is reached",
                        deleted.name().text());
            }
        } catch (IOException failure) {
            RookLogger.LOG.warn("Failed to delete copies of recordings: {}", failure.toString());
        }
    }
}
