/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.config;

import ac.rook.core.config.section.ConfigSection;
import ac.rook.plugin.config.Environment;

import java.util.Optional;

// storage.yml. Without a type nothing is stored or deleted until the file is correct
public record StorageConfig(Optional<StorageType> type, String workFolder, String folder, S3Config s3) {

    public static final StorageConfig UNREADABLE =
            new StorageConfig(Optional.empty(), "", "", new S3Config("", "", "", "", "", ""));

    public static StorageConfig read(ConfigSection file, Environment environment) {
        Reader reader = new Reader(file, environment);
        String word = reader.text("type", "local");
        Optional<StorageType> type = StorageType.of(word);
        if (type.isEmpty()) {
            file.report("type", "no storage named " + word);
        }
        StorageConfig read = new StorageConfig(
                type,
                reader.text("work-folder", ""),
                new Reader(file.section("folder"), environment).text("path", ""),
                s3(file.section("s3"), environment));
        return read.complete(file) ? read : new StorageConfig(Optional.empty(), read.workFolder, "", read.s3);
    }

    private static S3Config s3(ConfigSection section, Environment environment) {
        Reader reader = new Reader(section, environment);
        return new S3Config(
                reader.text("endpoint", ""),
                reader.text("region", "auto"),
                reader.text("bucket", ""),
                reader.text("prefix", "rook/"),
                reader.secret("access-key"),
                reader.secret("secret-key"));
    }

    private boolean complete(ConfigSection file) {
        if (type.equals(Optional.of(StorageType.FOLDER)) && folder.isEmpty()) {
            file.report("folder.path", "empty");
            return false;
        }
        if (type.equals(Optional.of(StorageType.S3))
                && (s3.endpoint().isEmpty() || s3.bucket().isEmpty())) {
            file.report("s3", "endpoint and bucket must be set");
            return false;
        }
        return true;
    }

    private record Reader(ConfigSection section, Environment environment) {

        String text(String key, String fallback) {
            return fill(key, section.text(key, fallback));
        }

        String secret(String key) {
            return fill(key, section.secret(key));
        }

        private String fill(String key, String written) {
            return environment
                    .fill(written, name -> section.report(key, "missing environment variable " + name))
                    .strip();
        }
    }
}
