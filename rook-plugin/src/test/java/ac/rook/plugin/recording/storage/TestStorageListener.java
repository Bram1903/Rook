/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage;

import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.storage.failure.StorageFailure;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// what a storage says of itself, as a plugin would hear it
public final class TestStorageListener implements StorageListener {

    private final List<String> stored = new CopyOnWriteArrayList<>();
    private volatile boolean stopped;

    public List<String> stored() {
        return stored;
    }

    public void stop() {
        stopped = true;
    }

    @Override
    public boolean stored(RecordingDetails recording) {
        if (!stopped) {
            stored.add(recording.name().text());
        }
        return !stopped;
    }

    @Override
    public void failing(StorageFailure failure, String cause) {}

    @Override
    public void working() {}
}
