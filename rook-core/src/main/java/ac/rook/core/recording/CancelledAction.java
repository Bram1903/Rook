/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

public record CancelledAction(String action, String subject, String details, String plugin) {

    public static final EventType<CancelledAction> TYPE = EventType.of(
            "cancelled",
            Field.text("action", CancelledAction::action),
            Field.text("subject", CancelledAction::subject),
            Field.text("details", CancelledAction::details),
            Field.text("plugin", CancelledAction::plugin));
}
