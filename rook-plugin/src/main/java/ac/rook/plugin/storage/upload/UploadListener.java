/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.upload;

import ac.rook.plugin.storage.failure.StorageFailure;

// hears once that uploads fail, and once that all of them work again. In that order, and the queue waits for it
public interface UploadListener {

    void failing(StorageFailure failure, String cause);

    void working();
}
