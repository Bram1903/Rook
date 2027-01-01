/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage;

import ac.rook.core.RookLogger;
import ac.rook.plugin.config.reload.ConfigReload;
import ac.rook.plugin.storage.config.StorageConfig;
import ac.rook.plugin.storage.config.StorageType;

import java.io.IOException;
import java.util.Optional;

// uses storage.yml again after a reload, and checks that the storage works
public final class StorageReload {

    private final StorageConfig started;
    private final StorageFactory factory;
    private final RecordingStorage storage;

    public StorageReload(StorageConfig started, StorageFactory factory, RecordingStorage storage) {
        this.started = started;
        this.factory = factory;
        this.storage = storage;
    }

    public void listen(ConfigReload reload) {
        check();
        reload.listen((read, _) -> reloaded(read.storage()));
    }

    private void reloaded(StorageConfig read) {
        if (needsRestart(read)) {
            RookLogger.LOG.warn("Restart the server to apply the changes to type and work-folder in storage.yml");
            return;
        }
        Optional<RecordingStore> store = factory.shared(read);
        if (store.isPresent() && storage.shared()) {
            storage.use(store.get());
            check();
        }
    }

    // a file that is not correct has no type, and any shared one may follow it
    private boolean needsRestart(StorageConfig read) {
        if (read.type().isEmpty()) {
            return false;
        }
        boolean corrected = started.type().isEmpty() && read.type().get() != StorageType.LOCAL;
        return !corrected && !read.type().equals(started.type())
                || !read.workFolder().equals(started.workFolder());
    }

    private void check() {
        RecordingStore store = storage.store();
        Thread.ofVirtual().name("Rook Storage Check").start(() -> {
            try {
                store.check();
            } catch (IOException | RuntimeException failure) {
                RookLogger.LOG.warn("Failed to use the storage for recordings: {}", failure.toString());
            }
        });
    }
}
