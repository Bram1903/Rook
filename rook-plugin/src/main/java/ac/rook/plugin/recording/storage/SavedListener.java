/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage;

import ac.rook.plugin.recording.details.RecordingDetails;

import java.nio.file.Path;

// gets a recording once it is saved, or before it is deleted, with its file on this server
@FunctionalInterface
public interface SavedListener {

    void saved(RecordingDetails recording, Path file);
}
