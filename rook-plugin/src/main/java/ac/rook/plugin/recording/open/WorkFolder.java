/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.open;

import ac.rook.core.RookLogger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

// where this server has what runs, waits or is damaged. One server uses it alone
public final class WorkFolder implements AutoCloseable {

    private final Path path;
    private final FolderLock lock;
    private final OpenRecordings open;
    private final DamagedRecordings damaged;

    public WorkFolder(Path path) {
        this.path = path;
        this.lock = FolderLock.of(path);
        this.open = new OpenRecordings(path);
        this.damaged = new DamagedRecordings(path);

        if (lock.lockedElsewhere()) {
            RookLogger.LOG.warn("Another server is using {}, so nothing in it will be recovered or deleted", path);
        }
    }

    public Path path() {
        return path;
    }

    // false where another server may still write what is in it
    public boolean exclusive() {
        return !lock.lockedElsewhere();
    }

    public OpenRecordings open() {
        return open;
    }

    public DamagedRecordings damaged() {
        return damaged;
    }

    // called before the first recording starts
    public List<Path> unclosed() {
        try {
            return exclusive() ? open.unclosed() : List.of();
        } catch (IOException failure) {
            RookLogger.LOG.warn("Failed to read the open recordings: {}", failure.toString());
            return List.of();
        }
    }

    // more than enough where the disk size is unknown
    public long freeBytes() {
        try {
            return Files.getFileStore(Files.createDirectories(path)).getUsableSpace();
        } catch (IOException unknown) {
            return Long.MAX_VALUE;
        }
    }

    @Override
    public void close() {
        lock.close();
    }
}
