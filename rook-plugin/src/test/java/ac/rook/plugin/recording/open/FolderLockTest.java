/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.open;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FolderLockTest {

    @TempDir
    Path root;

    @Test
    void onlyOneHasItAndAFileLeftBehindIsNoLock() throws IOException {
        Files.createFile(root.resolve(".lock"));

        try (FolderLock first = FolderLock.of(root);
                FolderLock second = FolderLock.of(root)) {
            assertThat(first.lockedElsewhere()).isFalse();
            assertThat(second.lockedElsewhere()).isTrue();
        }
        try (FolderLock next = FolderLock.of(root)) {
            assertThat(next.lockedElsewhere()).isFalse();
        }
    }

    @Test
    void aFolderWithoutLocksIsNotTheOneOfAnotherServer() throws IOException {
        Path file = Files.createFile(root.resolve("file"));

        try (FolderLock lock = FolderLock.of(file)) {
            assertThat(lock.lockedElsewhere()).isFalse();
        }
    }
}
