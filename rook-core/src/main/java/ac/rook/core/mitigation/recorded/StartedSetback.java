/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.recorded;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;
import ac.rook.core.simulation.setback.SetbackPath;

public record StartedSetback(boolean vehicle, SetbackPath path) {

    public static final EventType<StartedSetback> TYPE = EventType.of(
            "setback",
            Field.bool("vehicle", StartedSetback::vehicle),
            Field.number("places", started -> started.path().positions().size()),
            Field.decimal("x", started -> started.path().end().x()),
            Field.decimal("y", started -> started.path().end().y()),
            Field.decimal("z", started -> started.path().end().z()),
            Field.decimal("back", started -> started.path().startDistance()),
            Field.decimal("moved", started -> started.path().endDistance()),
            Field.decimal("lower", started -> started.path().dropped()));
}
