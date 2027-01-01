/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.upload;

import ac.rook.plugin.storage.failure.StorageFailure;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

// whether uploads work, and when somebody hears of it
final class UploadHealth {

    private static final int MAX_SILENT_FAILURES = 2;

    private final UploadListener listener;
    private final Set<Upload> failed = new HashSet<>();
    private int failures;
    private @Nullable StorageFailure alerted;
    private UploadStatus.@Nullable Failing failing;

    UploadHealth(UploadListener listener) {
        this.listener = listener;
    }

    Optional<UploadStatus.Failing> failing() {
        return Optional.ofNullable(failing);
    }

    void failed(Upload upload, StorageFailure failure, String cause) {
        failed.add(upload);
        failures++;
        failing = new UploadStatus.Failing(failure, cause, failing == null ? Instant.now() : failing.since());
        // a connection that is gone for a moment is nothing to alert staff about
        boolean silent = failure == StorageFailure.UNREACHABLE && failures <= MAX_SILENT_FAILURES;
        if (!silent && alerted != failure) {
            alerted = failure;
            listener.failing(failure, cause);
        }
    }

    // a storage that is almost full still takes small files, so what failed before has to work too
    void stored(Upload upload) {
        failed.remove(upload);
        failures = 0;
        if (!failed.isEmpty()) {
            return;
        }
        failing = null;
        if (alerted != null) {
            alerted = null;
            listener.working();
        }
    }

    // it says nothing of the storage
    void dropped(Upload upload) {
        failed.remove(upload);
    }
}
