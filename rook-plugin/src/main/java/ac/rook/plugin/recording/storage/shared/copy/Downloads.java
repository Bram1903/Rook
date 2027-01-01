/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.shared.copy;

import ac.rook.core.RookLogger;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.storage.RecordingStore;
import ac.rook.plugin.storage.object.Sha256;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

// loads a recording of any server onto this disk, once for all who watch it
public final class Downloads {

    private static final int MAX_ATTEMPTS = 2;

    private final LocalCopies copies;
    private final Map<RecordingId, ReentrantLock> loading = new ConcurrentHashMap<>();

    public Downloads(LocalCopies copies) {
        this.copies = copies;
    }

    // empty where it is gone
    public Optional<Path> file(RecordingDetails details, RecordingStore store) throws IOException {
        ReentrantLock lock = loading.computeIfAbsent(details.id(), _ -> new ReentrantLock());
        lock.lock();
        try {
            Optional<Path> copy = copies.use(details.id());
            return copy.isPresent() ? copy : load(details, store);
        } finally {
            lock.unlock();
            loading.remove(details.id(), lock);
        }
    }

    private Optional<Path> load(RecordingDetails details, RecordingStore store) throws IOException {
        Path loaded = copies.newDownload(details.bytes());
        try {
            for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
                if (!store.load(details, loaded)) {
                    return Optional.empty();
                }
                if (matches(details, loaded)) {
                    return Optional.of(copies.addDownload(details.id(), loaded));
                }
                RookLogger.LOG.warn(
                        "Recording {} was damaged during the download",
                        details.name().text());
            }
            throw new IOException("The recording is damaged in the storage");
        } finally {
            Files.deleteIfExists(loaded);
        }
    }

    // details that were read again have no checksum. The recording has some of its own then
    private static boolean matches(RecordingDetails details, Path loaded) throws IOException {
        Optional<String> expected = details.sha256();
        return expected.isEmpty() || expected.get().equals(Sha256.of(loaded));
    }
}
