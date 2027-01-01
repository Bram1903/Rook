/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.config;

import ac.rook.core.config.section.MemorySection;
import ac.rook.plugin.config.Environment;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class StorageConfigTest {

    private static final Environment ENVIRONMENT = new Environment(Map.of("KEY", "a$b", "POD", "sky-1")::get);

    @Test
    void anEmptyFileIsLocal() {
        assertThat(read(Map.of()).type()).contains(StorageType.LOCAL);
    }

    @Test
    void takesEnvironmentVariablesAndLeavesOneThatIsNotSet() {
        StorageConfig read = read(Map.of(
                "type", "s3",
                "work-folder", "/data/${POD}",
                "s3.endpoint", "http://localhost:9000",
                "s3.bucket", "rook",
                "s3.access-key", "${KEY}",
                "s3.secret-key", "${OTHER}"));

        assertThat(read.type()).contains(StorageType.S3);
        assertThat(read.workFolder()).isEqualTo("/data/sky-1");
        assertThat(read.s3().accessKey()).isEqualTo("a$b");
        assertThat(read.s3().secretKey()).isEqualTo("${OTHER}");
        assertThat(read.toString()).doesNotContain("a$b");
    }

    @Test
    void anUnknownTypeOrOneWithoutItsPlaceIsNoTypeRatherThanLocal() {
        assertThat(read(Map.of("type", "s4")).type()).isEqualTo(Optional.empty());
        assertThat(read(Map.of("type", "folder")).type()).isEqualTo(Optional.empty());
        assertThat(read(Map.of("type", "s3")).type()).isEqualTo(Optional.empty());
    }

    @Test
    void onlyHttpToAnotherMachineIsUnprotected() {
        assertThat(s3("http://minio:9000").unencrypted()).isTrue();
        assertThat(s3("http://localhost.example.com").unencrypted()).isTrue();
        assertThat(s3("http://localhost:9000").unencrypted()).isFalse();
        assertThat(s3("http://127.0.0.1:9000").unencrypted()).isFalse();
        assertThat(s3("https://s3.example.com").unencrypted()).isFalse();
        assertThat(s3("s3.example.com").unencrypted()).isFalse();
    }

    private static S3Config s3(String endpoint) {
        return new S3Config(endpoint, "auto", "rook", "", "", "");
    }

    private static StorageConfig read(Map<String, String> values) {
        return StorageConfig.read(new MemorySection(values), ENVIRONMENT);
    }
}
