/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.recorded.cancel;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

public record StoppedAction(MitigationType mitigation, String event) {

    public static final EventType<StoppedAction> TYPE = EventType.of(
            "stopped",
            Field.text("type", stopped -> stopped.mitigation().name()),
            Field.text("event", StoppedAction::event));
}
