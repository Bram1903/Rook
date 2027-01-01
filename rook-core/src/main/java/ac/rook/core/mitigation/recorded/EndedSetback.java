/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.recorded;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

public record EndedSetback(boolean vehicle, long started) {

    public static final EventType<EndedSetback> TYPE = EventType.of(
            "setback-end", Field.bool("vehicle", EndedSetback::vehicle), Field.time("started", EndedSetback::started));
}
