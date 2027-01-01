/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation.level;

import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

public record StoredLevel(boolean family, String name, int level, long fallingSince) {

    public static final EventType<StoredLevel> TYPE = EventType.of(
            "rejoin-level",
            Field.bool("family", StoredLevel::family),
            Field.text("name", StoredLevel::name),
            Field.number("level", StoredLevel::level),
            Field.time("falling-since", StoredLevel::fallingSince));

    public static StoredLevel read(EventFields fields, long offset) {
        return new StoredLevel(
                fields.bool("family"),
                fields.text("name"),
                (int) fields.number("level"),
                fields.time("falling-since") + offset);
    }
}
