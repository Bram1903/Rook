/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.request;

import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

public enum RecordingLabel {
    LEGIT,
    CHEATING,
    UNKNOWN;

    @Getter
    private final String word = name().toLowerCase(Locale.ROOT);

    public static @Nullable RecordingLabel of(String word) {
        for (RecordingLabel label : values()) {
            if (label.word.equals(word)) {
                return label;
            }
        }
        return null;
    }
}
