/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.recorded;

import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

public record EndedMitigation(Mitigation mitigation) {

    public static final EventType<EndedMitigation> TYPE = EventType.of(
            "mitigate-end", Field.text("step", ended -> ended.mitigation().name()));
}
