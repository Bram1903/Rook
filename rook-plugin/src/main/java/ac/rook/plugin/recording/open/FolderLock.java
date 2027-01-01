/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.open;

import ac.rook.core.RookLogger;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

// so that no second server recovers and deletes what this one still writes
final class FolderLock implements AutoCloseable {

    private final @Nullable FileChannel file;
    private final boolean lockedElsewhere;

    private FolderLock(@Nullable FileChannel file, boolean lockedElsewhere) {
        this.file = file;
        this.lockedElsewhere = lockedElsewhere;
    }

    static FolderLock of(Path folder) {
        FileChannel file = null;
        try {
            Path path = Files.createDirectories(folder).resolve(".lock");
            file = FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            if (file.tryLock() != null) {
                return new FolderLock(file, false);
            }
        } catch (OverlappingFileLockException alreadyLocked) {
            RookLogger.LOG.debug("{} is locked by this process", folder);
        } catch (IOException unsupported) {
            RookLogger.LOG.warn(
                    "Failed to lock {}, so make sure that no other server uses this folder: {}",
                    folder,
                    unsupported.toString());
            close(file);
            return new FolderLock(null, false);
        }
        close(file);
        return new FolderLock(null, true);
    }

    // by another server
    boolean lockedElsewhere() {
        return lockedElsewhere;
    }

    @Override
    public void close() {
        close(file);
    }

    private static void close(@Nullable FileChannel file) {
        try {
            if (file != null) {
                file.close();
            }
        } catch (IOException failure) {
            RookLogger.LOG.debug("Failed to close the lock: {}", failure.toString());
        }
    }
}
