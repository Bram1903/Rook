/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.entry;

import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.event.EventType;

public record RecordedEvent(long nanos, String name, EventFields fields) {

    private static final int OBJECT_BYTES = 128;

    public boolean is(EventType<?> type) {
        return name.equals(type.name());
    }

    public long memory() {
        return OBJECT_BYTES + (long) Character.BYTES * fields.characters();
    }
}
