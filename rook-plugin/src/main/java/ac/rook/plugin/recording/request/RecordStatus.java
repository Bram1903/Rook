/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.request;

import ac.rook.api.recording.RookRecordingStatus;
import ac.rook.core.recording.request.RecordingLabel;

public record RecordStatus(RookRecordingStatus state, RecordingLabel label) {}
