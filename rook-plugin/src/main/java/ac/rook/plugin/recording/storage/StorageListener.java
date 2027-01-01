/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage;

import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.storage.upload.UploadListener;

// hears what becomes of the recordings of this server
public interface StorageListener extends UploadListener {

    // the storage has it now. False where nobody can hear of it any more, since the server stops
    boolean stored(RecordingDetails recording);
}
