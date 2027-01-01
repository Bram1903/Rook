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
import ac.rook.plugin.storage.failure.StorageFailure;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

// the storage a plugin registered, which fails while there is none
public final class RegisteredStore implements RecordingStore {

    // it registers after Rook has started, so at first this is no reason for an alert
    private static final RecordingStore NONE =
            new UnavailableStore(StorageFailure.UNREACHABLE, "no plugin has registered a storage");

    private final AtomicReference<RecordingStore> registered = new AtomicReference<>(NONE);

    // false where there is another
    public boolean register(RecordingStore store) {
        return registered.compareAndSet(NONE, store);
    }

    public void unregister(RecordingStore store) {
        registered.compareAndSet(store, NONE);
    }

    @Override
    public void save(RecordingDetails details, Path file) throws IOException {
        registered.get().save(details, file);
    }

    @Override
    public List<RecordingDetails> find(RecordingQuery query) throws IOException {
        return registered.get().find(query);
    }

    @Override
    public boolean load(RecordingDetails recording, Path target) throws IOException {
        return registered.get().load(recording, target);
    }

    @Override
    public void delete(RecordingDetails recording) throws IOException {
        registered.get().delete(recording);
    }
}
