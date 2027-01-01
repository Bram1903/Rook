/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3.response;

import ac.rook.plugin.storage.failure.StorageFailure;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class S3ErrorTest {

    @Test
    void sortsWhatAServerSays() {
        assertThat(failure(507, "XMinioStorageFull")).isEqualTo(StorageFailure.FULL);
        assertThat(failure(507, "")).isEqualTo(StorageFailure.FULL);
        assertThat(failure(403, "QuotaExceeded")).isEqualTo(StorageFailure.FULL);
        assertThat(failure(403, "SignatureDoesNotMatch")).isEqualTo(StorageFailure.DENIED);
        assertThat(failure(404, "NoSuchBucket")).isEqualTo(StorageFailure.DENIED);
        assertThat(failure(400, "RequestTimeout")).isEqualTo(StorageFailure.UNREACHABLE);
        assertThat(failure(503, "SlowDown")).isEqualTo(StorageFailure.UNREACHABLE);
        assertThat(failure(400, "EntityTooLarge")).isEqualTo(StorageFailure.NOT_ACCEPTED);
    }

    @Test
    void takesOnlyTheCodeAndTheMessageOfAResponse() {
        S3Error error = S3Error.read(
                403,
                "",
                "<?xml version=\"1.0\"?><Error><Code>SignatureDoesNotMatch</Code><Message>No match</Message>"
                        + "<AWSAccessKeyId>secret</AWSAccessKeyId></Error>");

        assertThat(error.exception()).hasToString("status 403, SignatureDoesNotMatch: No match");
        assertThat(S3Error.read(502, "", "<html>Bad gateway").exception()).hasToString("status 502");
    }

    @Test
    void aFullRustFsSaysSoInAHeader() {
        assertThat(S3Error.read(503, "disk_full", "").failure()).isEqualTo(StorageFailure.FULL);
        assertThat(S3Error.read(503, "", "").failure()).isEqualTo(StorageFailure.UNREACHABLE);
    }

    @Test
    void aMessageIsOneLineThatEnds() {
        S3Error error = S3Error.read(
                403, "", "<Error><Code>Denied</Code><Message>no\n[INFO] fine" + "a".repeat(999) + "</Message></Error>");

        assertThat(error.message()).startsWith("no [INFO] fine").hasSize(200);
    }

    private static StorageFailure failure(int status, String code) {
        return new S3Error(status, code, "").failure();
    }
}
