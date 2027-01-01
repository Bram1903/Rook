/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.recordings;

import ac.rook.plugin.recording.export.StaffExports;
import ac.rook.plugin.recording.saved.SavedRecordings;

// what staff can do with the saved recordings
public record RecordingActions(SavedRecordings saved, StaffExports exports, WatchedRecording watched) {}
