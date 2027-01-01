/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3;

import ac.rook.core.recording.file.container.FileBytes;
import ac.rook.plugin.storage.config.S3Config;
import ac.rook.plugin.storage.failure.StorageFailure;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

// on the server of ROOK_TEST_S3 with its bucket rook-test
@EnabledIfEnvironmentVariable(named = "ROOK_TEST_S3", matches = "http.+")
class S3ObjectsTest {

    private static final String SERVER = System.getenv("ROOK_TEST_S3");
    private static final String ACCESS = System.getenv("ROOK_TEST_S3_ACCESS");
    private static final String SECRET = System.getenv("ROOK_TEST_S3_SECRET");

    private final String prefix = UUID.randomUUID() + "/";
    private final S3Objects objects = objects(SERVER, "rook-test", SECRET);

    @TempDir
    Path folder;

    @Test
    void aLargeFileComesBackAsItWasAndInParts() throws Exception {
        byte[] content = new byte[20 << 20];
        new Random(1).nextBytes(content);
        objects.put("large", Files.write(folder.resolve("large"), content));

        assertThat(objects.load("large", Files.write(folder.resolve("loaded"), new byte[21 << 20]), content.length))
                .isTrue();
        assertThat(folder.resolve("loaded")).hasBinaryContent(content);
        try (FileBytes bytes = objects.open("large").orElseThrow()) {
            assertThat(bytes.size()).isEqualTo(content.length);
            ByteBuffer end = ByteBuffer.allocate(100);
            bytes.read(end, content.length - 100L);
            assertThat(end.array()).isEqualTo(Arrays.copyOfRange(content, content.length - 100, content.length));
        }
    }

    @Test
    void aListHasMoreThanOnePage() throws Exception {
        try (ExecutorService threads = Executors.newFixedThreadPool(32)) {
            for (int file = 0; file < 1100; file++) {
                String key = "many/%04d".formatted(file);
                threads.submit(() -> {
                    objects.put(key, new byte[0]);
                    return key;
                });
            }
        }
        List<String> keys = new ArrayList<>();
        objects.list("many/", object -> keys.add(object.key()));

        assertThat(keys).hasSize(1100).isSorted().startsWith("many/0000").endsWith("many/1099");
        assertThat(objects.folders("")).containsExactly("many");
    }

    @Test
    void whatIsNotThereIsNoFailure() throws IOException {
        assertThat(objects.get("none")).isEmpty();
        assertThat(objects.open("none")).isEmpty();
        assertThat(objects.load("none", folder.resolve("none"), 1)).isFalse();
        objects.delete("none");
    }

    @Test
    void saysWhyItFails() {
        assertThat(failure(objects(SERVER, "rook-test", "wrong"))).isEqualTo(StorageFailure.DENIED);
        // some servers create a bucket with the first file, so this one is listed
        S3Objects noBucket = objects(SERVER, "none-" + UUID.randomUUID(), SECRET);
        assertThat(StorageFailure.of(catchThrowableOfType(IOException.class, () -> noBucket.list("", _ -> true))))
                .isEqualTo(StorageFailure.DENIED);
        assertThat(failure(objects("http://127.0.0.1:1", "rook-test", SECRET))).isEqualTo(StorageFailure.UNREACHABLE);
    }

    // on a server with a very small disk
    @Test
    @EnabledIfEnvironmentVariable(named = "ROOK_TEST_S3_FULL", matches = "http.+")
    void aFullServerIsFull() throws IOException {
        S3Objects small = objects(System.getenv("ROOK_TEST_S3_FULL"), "rook-test", SECRET);
        byte[] content = new byte[8 << 20];
        new Random(1).nextBytes(content);
        IOException failure = null;
        for (int file = 0; file < 60 && failure == null; file++) {
            String key = "full/" + file;
            failure = catchThrowableOfType(IOException.class, () -> small.put(key, content));
        }

        assertThat(failure).isNotNull();
        assertThat(StorageFailure.of(failure)).as(failure.toString()).isEqualTo(StorageFailure.FULL);
    }

    private S3Objects objects(String server, String bucket, String secret) {
        return new S3Objects(new S3Config(server, "us-east-1", bucket, prefix, ACCESS, secret));
    }

    private static StorageFailure failure(S3Objects objects) {
        return StorageFailure.of(catchThrowableOfType(IOException.class, () -> objects.put("key", new byte[1])));
    }
}
