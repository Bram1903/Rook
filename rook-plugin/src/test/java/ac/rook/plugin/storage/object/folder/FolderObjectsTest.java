/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.folder;

import ac.rook.plugin.storage.object.ObjectStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;

// whoever writes to a shared folder can put a link into it
class FolderObjectsTest {

    @TempDir
    Path folder;

    private Path outside;
    private FolderObjects objects;

    @BeforeEach
    void link() throws IOException {
        outside = Files.createDirectories(folder.resolve("world"));
        Files.write(outside.resolve("level.dat"), new byte[] {1, 2, 3});
        Path shared = Files.createDirectories(folder.resolve("shared"));
        objects = new FolderObjects(shared);
        objects.put("checked/real", new byte[] {4});
        Files.createSymbolicLink(shared.resolve("checked/link"), outside);
        Files.createSymbolicLink(shared.resolve("checked/file"), outside.resolve("level.dat"));
    }

    @Test
    void aListLeavesLinksOut() throws IOException {
        List<String> keys = new ArrayList<>();
        objects.list("checked/", object -> keys.add(object.key()));

        assertThat(keys).containsExactly("checked/real");
        assertThat(objects.folders("checked/")).isEmpty();
    }

    @Test
    void nothingIsReadWrittenOrDeletedThroughALink() {
        for (String key : List.of("checked/link/level.dat", "checked/file")) {
            assertThatIOException().isThrownBy(() -> objects.delete(key)).withMessageContaining("is a symbolic link");
            assertThatIOException().isThrownBy(() -> objects.get(key));
            assertThatIOException().isThrownBy(() -> objects.open(key));
            assertThatIOException().isThrownBy(() -> objects.load(key, folder.resolve("loaded"), 3));
            assertThatIOException().isThrownBy(() -> objects.put(key, new byte[1]));
        }

        assertThat(outside.resolve("level.dat")).hasBinaryContent(new byte[] {1, 2, 3});
    }

    // an owner may put it on another disk
    @Test
    void theFolderItselfMayBeALink() throws IOException {
        Path link = Files.createSymbolicLink(folder.resolve("recordings"), folder.resolve("shared"));

        assertThat(new FolderObjects(link).get("checked/real")).contains(new byte[] {4});
    }

    @Test
    void aFileIsNeverLargerThanItMayBe() throws IOException {
        objects.put("large", new byte[ObjectStore.MAX_READ + 1]);
        objects.put("largest", new byte[ObjectStore.MAX_READ]);

        assertThat(objects.get("large")).isEmpty();
        assertThat(objects.get("largest")).isPresent();
        assertThatIOException().isThrownBy(() -> objects.load("large", folder.resolve("loaded"), 100));
    }
}
