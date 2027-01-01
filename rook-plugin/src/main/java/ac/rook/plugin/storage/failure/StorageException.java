/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.failure;

import java.io.IOException;

public final class StorageException extends IOException {

    private final StorageFailure failure;

    public StorageException(StorageFailure failure, String message) {
        super(message);
        this.failure = failure;
    }

    public StorageFailure failure() {
        return failure;
    }

    // the name of the exception says nothing to a server owner
    @Override
    public String toString() {
        return getMessage();
    }
}
