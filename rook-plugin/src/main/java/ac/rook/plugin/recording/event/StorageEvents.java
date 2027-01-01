/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.event;

import ac.rook.api.recording.store.RookStorageStatus;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.recording.event.PaperRecordingStorageEvent;
import ac.rook.plugin.api.recording.event.PaperRecordingStoredEvent;
import ac.rook.plugin.api.recording.store.PaperStoredRecording;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.storage.StorageListener;
import ac.rook.plugin.storage.failure.StorageFailure;
import ac.rook.plugin.storage.upload.UploadListener;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

// passes on what happens in the storage to staff and to plugins, one after another and on a thread of its own, so that
// no upload waits for a listener
public final class StorageEvents implements StorageListener {

    private final EventListeners<PaperRecordingStoredEvent> stored;
    private final EventListeners<PaperRecordingStorageEvent> statuses;
    private final UploadListener alerts;
    private final CountDownLatch started = new CountDownLatch(1);
    private final ExecutorService thread = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("Rook Storage Events").factory());

    public StorageEvents(PaperRookEvents events, UploadListener alerts) {
        this.stored = events.listeners(PaperRecordingStoredEvent.class);
        this.statuses = events.listeners(PaperRecordingStorageEvent.class);
        this.alerts = alerts;

        thread.execute(this::awaitStart);
    }

    // once every plugin is enabled and listens
    public void start() {
        started.countDown();
    }

    // the plugins that listened are disabled by now
    public void stop() {
        thread.shutdown();
        started.countDown();
    }

    @Override
    public boolean stored(RecordingDetails recording) {
        return raise(() -> stored.call(new PaperRecordingStoredEvent(new PaperStoredRecording(recording))));
    }

    @Override
    public void failing(StorageFailure failure, String cause) {
        RookStorageStatus status = switch (failure) {
            case UNREACHABLE, NOT_ACCEPTED -> RookStorageStatus.UNREACHABLE;
            case FULL -> RookStorageStatus.FULL;
            case DENIED -> RookStorageStatus.DENIED;
        };
        raise(() -> {
            alerts.failing(failure, cause);
            statuses.call(new PaperRecordingStorageEvent(status, cause));
        });
    }

    @Override
    public void working() {
        raise(() -> {
            alerts.working();
            statuses.call(new PaperRecordingStorageEvent(RookStorageStatus.WORKING, ""));
        });
    }

    private boolean raise(Runnable event) {
        try {
            thread.execute(event);
            return true;
        } catch (RejectedExecutionException stopped) {
            return false;
        }
    }

    private void awaitStart() {
        try {
            started.await();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
