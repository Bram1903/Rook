/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3.response;

import ac.rook.plugin.storage.failure.StorageException;
import ac.rook.plugin.storage.failure.StorageFailure;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Set;

// https://docs.aws.amazon.com/AmazonS3/latest/API/ErrorResponses.html, and what compatible servers add
public record S3Error(int status, String code, String message) {

    // RustFS says only here that it is full
    private static final String CAUSE_HEADER = "x-rustfs-503-subcause";
    private static final String DISK_FULL = "disk_full";
    private static final int INSUFFICIENT_STORAGE = 507;
    private static final int TOO_LARGE = 413;
    private static final int TOO_MANY = 429;
    private static final int MAX_TEXT = 200;
    private static final Set<String> FULL = Set.of(
            "XMinioStorageFull",
            "XMinioAdminBucketQuotaExceeded",
            "InsufficientStorage",
            "QuotaExceeded",
            "BucketQuotaExceeded");
    private static final Set<String> NOT_ACCEPTED = Set.of("EntityTooLarge", "KeyTooLongError");
    // these have a status that says otherwise
    private static final Set<String> TRY_AGAIN =
            Set.of("RequestTimeout", "SlowDown", "BadDigest", "XAmzContentSHA256Mismatch", "IncompleteBody");

    public static S3Error of(HttpResponse<byte[]> response) {
        String cause = response.headers().firstValue(CAUSE_HEADER).orElse("");
        return read(response.statusCode(), cause, new String(response.body(), StandardCharsets.UTF_8));
    }

    static S3Error read(int status, String cause, String body) {
        if (cause.equals(DISK_FULL)) {
            return new S3Error(INSUFFICIENT_STORAGE, "", "the storage has no disk space left");
        }
        try {
            S3Xml error = S3Xml.read(body);
            return new S3Error(status, line(error.text("Code")), line(error.text("Message")));
        } catch (IOException other) {
            return new S3Error(status, "", "");
        }
    }

    public StorageException exception() {
        String text =
                "status " + status + (code.isEmpty() ? "" : ", " + code) + (message.isEmpty() ? "" : ": " + message);
        return new StorageException(failure(), text);
    }

    // the console and staff see it, so it is one line that ends
    private static String line(String text) {
        String line = text.replaceAll("\\p{C}", " ");
        return line.length() > MAX_TEXT ? line.substring(0, MAX_TEXT) : line;
    }

    StorageFailure failure() {
        if (status == INSUFFICIENT_STORAGE || FULL.contains(code)) {
            return StorageFailure.FULL;
        }
        if (status == TOO_LARGE || NOT_ACCEPTED.contains(code)) {
            return StorageFailure.NOT_ACCEPTED;
        }
        boolean server = status >= 500 || status == TOO_MANY || TRY_AGAIN.contains(code);
        return server ? StorageFailure.UNREACHABLE : StorageFailure.DENIED;
    }
}
