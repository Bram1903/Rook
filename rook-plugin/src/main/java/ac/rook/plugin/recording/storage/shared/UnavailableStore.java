/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.shared;

import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.recording.storage.RecordingStore;
import ac.rook.plugin.storage.failure.StorageException;
import ac.rook.plugin.storage.failure.StorageFailure;

import java.nio.file.Path;
import java.util.List;

// until storage.yml is correct, or a plugin has registered its storage
public record UnavailableStore(StorageFailure failure, String cause) implements RecordingStore {

    @Override
    public void save(RecordingDetails details, Path file) throws StorageException {
        throw exception();
    }

    @Override
    public List<RecordingDetails> find(RecordingQuery query) throws StorageException {
        throw exception();
    }

    @Override
    public boolean load(RecordingDetails recording, Path target) throws StorageException {
        throw exception();
    }

    @Override
    public void delete(RecordingDetails recording) throws StorageException {
        throw exception();
    }

    @Override
    public void check() throws StorageException {
        throw exception();
    }

    private StorageException exception() {
        return new StorageException(failure, cause);
    }
}
