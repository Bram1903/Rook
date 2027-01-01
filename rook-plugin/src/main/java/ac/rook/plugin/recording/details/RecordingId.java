/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.details;

import ac.rook.core.recording.save.SaveReason;

import java.util.UUID;

// which recording it is. No other one of the network has the same name
public record RecordingId(RecordingName name, RecordingKind kind, UUID player) {

    public boolean manual() {
        return kind == RecordingKind.MANUAL;
    }

    // deleted last, as a ban of Rook or of another plugin needs it
    public boolean evidence() {
        String word = name.word();
        return word.equals(SaveReason.PUNISHED.word()) || word.equals(SaveReason.PLUGIN.word());
    }
}
