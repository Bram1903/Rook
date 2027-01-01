/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.folder;

import ac.rook.core.recording.file.container.FileBytes;
import ac.rook.plugin.storage.failure.StorageFailure;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class MountedObjectsTest {

    @TempDir
    Path folder;

    @Test
    void storesAsAnyFolder() throws IOException {
        MountedObjects objects = new MountedObjects(folder);
        List<String> keys = new ArrayList<>();
        objects.put("steve/a", new byte[] {1, 2, 3});
        objects.list("steve/", object -> keys.add(object.key()));

        assertThat(keys).containsExactly("steve/a");
        assertThat(objects.folders("")).containsExactly("steve");
        assertThat(objects.load("steve/a", folder.resolve("loaded"), 3)).isTrue();
        assertThat(folder.resolve("loaded")).hasBinaryContent(new byte[] {1, 2, 3});
        assertThat(objects.load("steve/b", folder.resolve("loaded"), 3)).isFalse();
        try (FileBytes bytes = objects.open("steve/a").orElseThrow()) {
            ByteBuffer read = ByteBuffer.allocate(2);
            assertThat(bytes.read(read, 1)).isEqualTo(2);
            assertThat(read.array()).containsExactly(2, 3);
        }
    }

    // its folder is only there while it is mounted
    @Test
    void aMountThatIsGoneFailsAndNothingIsWrittenInItsPlace() {
        Path gone = folder.resolve("mount/rook");
        MountedObjects objects = new MountedObjects(gone);

        IOException failure = catchThrowableOfType(IOException.class, () -> objects.put("a", new byte[1]));

        assertThat(StorageFailure.of(failure)).isEqualTo(StorageFailure.UNREACHABLE);
        assertThat(gone).doesNotExist();
    }
}
