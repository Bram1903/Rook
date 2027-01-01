/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.save;

import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

public enum SaveReason {
    PUNISHED,
    DISCONNECTED,
    FLAGGED,
    MITIGATED,
    NOTED,
    LABELLED,
    ALWAYS,
    PLUGIN; // by a plugin, so not a setting

    @Getter
    private final String word = name().toLowerCase(Locale.ROOT);

    public static @Nullable SaveReason of(String word) {
        for (SaveReason reason : values()) {
            if (reason.word.equals(word)) {
                return reason;
            }
        }
        return null;
    }
}
