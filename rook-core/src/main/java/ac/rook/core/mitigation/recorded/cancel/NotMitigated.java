/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.recorded.cancel;

import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

import java.util.Locale;

public record NotMitigated(Mitigation mitigation, String check, int flag, Reason reason) {

    public enum Reason {
        OFF,
        LASTING_OFF,
        SHIELDED,
        EXEMPT,
        NO_PLACE_TO_SET_BACK_TO;

        private final String word = name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    public static final EventType<NotMitigated> TYPE = EventType.of(
            "not-mitigated",
            Field.text("step", event -> event.mitigation().name()),
            Field.text("check", NotMitigated::check),
            Field.number("flag", NotMitigated::flag),
            Field.text("reason", event -> event.reason().word));
}
