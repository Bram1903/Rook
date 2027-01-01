/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.upload;

import ac.rook.plugin.storage.failure.StorageFailure;

import java.time.Instant;
import java.util.Optional;

public record UploadStatus(int waiting, Optional<Failing> failing) {

    public record Failing(StorageFailure failure, String cause, Instant since) {}
}
