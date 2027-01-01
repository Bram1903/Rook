/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.layout;

import ac.rook.plugin.storage.config.S3Config;
import ac.rook.plugin.storage.object.ObjectStore;
import ac.rook.plugin.storage.object.s3.S3Objects;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.UUID;

// the same as in a folder, on the server of ROOK_TEST_S3 with its bucket rook-test
@EnabledIfEnvironmentVariable(named = "ROOK_TEST_S3", matches = "http.+")
class S3RecordingStoreTest extends ObjectRecordingStoreTest {

    @Override
    ObjectStore createObjects() {
        return new S3Objects(new S3Config(
                System.getenv("ROOK_TEST_S3"),
                "us-east-1",
                "rook-test",
                "test " + UUID.randomUUID() + "/",
                System.getenv("ROOK_TEST_S3_ACCESS"),
                System.getenv("ROOK_TEST_S3_SECRET")));
    }
}
