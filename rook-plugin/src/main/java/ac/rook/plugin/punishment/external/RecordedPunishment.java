/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment.external;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

// a ban or a kick by staff or another plugin
record RecordedPunishment(String type, String words) {

    static final EventType<RecordedPunishment> TYPE = EventType.of(
            "external-punishment",
            Field.text("type", RecordedPunishment::type),
            Field.text("words", RecordedPunishment::words));
}
