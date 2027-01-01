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

public record StartedMitigation(Mitigation mitigation, String check, int flag, long ends) {

    public static final EventType<StartedMitigation> TYPE = EventType.of(
            "mitigate",
            Field.text("type", started -> started.mitigation().type().name()),
            Field.text("step", started -> started.mitigation().name()),
            Field.decimal("strength", started -> started.mitigation().strength()),
            Field.text("check", StartedMitigation::check),
            Field.number("flag", StartedMitigation::flag),
            Field.time("ends", StartedMitigation::ends));
}
