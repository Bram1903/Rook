/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording.store;

import ac.rook.api.recording.store.RookRecordingNotAcceptedException;
import ac.rook.api.recording.store.RookRecordingQuery;
import ac.rook.api.recording.store.RookRecordingStorage;
import ac.rook.api.recording.store.RookStorageFullException;
import ac.rook.core.RookLogger;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.recording.storage.RecordingStore;
import ac.rook.plugin.storage.failure.StorageException;
import ac.rook.plugin.storage.failure.StorageFailure;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;

// the storage of a plugin, as Rook uses one
public final class PluginStore implements RecordingStore {

    private final String plugin;
    private final RookRecordingStorage storage;
    private final AtomicBoolean logged = new AtomicBoolean();

    public PluginStore(String plugin, RookRecordingStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
    }

    @Override
    public void save(RecordingDetails details, Path file) throws IOException {
        call(() -> {
            storage.save(new PaperStoredRecording(details), file);
            return true;
        });
    }

    @Override
    public List<RecordingDetails> find(RecordingQuery query) throws IOException {
        return call(() -> storage.find(query(query)).stream()
                .limit(MAX_FOUND)
                .map(PaperStoredRecording::details)
                .toList());
    }

    @Override
    public boolean load(RecordingDetails recording, Path target) throws IOException {
        return call(() -> storage.load(new PaperStoredRecording(recording), target));
    }

    @Override
    public void delete(RecordingDetails recording) throws IOException {
        call(() -> {
            storage.delete(new PaperStoredRecording(recording));
            return true;
        });
    }

    private static RookRecordingQuery query(RecordingQuery query) {
        return switch (query) {
            case RecordingQuery.OfName(var player) -> RookRecordingQuery.ofPlayer(player);
            case RecordingQuery.OfPlayer(var uniqueId) -> RookRecordingQuery.ofPlayer(uniqueId);
            case RecordingQuery.Named(var recording) -> RookRecordingQuery.ofId(recording);
            case RecordingQuery.Newest() -> RookRecordingQuery.newest();
        };
    }

    // whatever a plugin throws is a failure of its storage, and never one of Rook
    private <T> T call(Callable<T> call) throws StorageException {
        try {
            return call.call();
        } catch (RookStorageFullException full) {
            throw failure(StorageFailure.FULL, full);
        } catch (RookRecordingNotAcceptedException notAccepted) {
            throw failure(StorageFailure.NOT_ACCEPTED, notAccepted);
        } catch (IOException failure) {
            throw failure(StorageFailure.UNREACHABLE, failure);
        } catch (Throwable bug) {
            if (logged.compareAndSet(false, true)) {
                RookLogger.LOG.error("The storage of {} failed", plugin, bug);
            }
            throw failure(StorageFailure.UNREACHABLE, bug);
        }
    }

    private StorageException failure(StorageFailure failure, Throwable cause) {
        String message = cause.getMessage() != null ? cause.getMessage() : cause.toString();
        return new StorageException(failure, plugin + ": " + message);
    }
}
