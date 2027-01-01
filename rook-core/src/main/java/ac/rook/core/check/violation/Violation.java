/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation;

import ac.rook.core.alert.PlayerStats;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

import java.util.UUID;

public record Violation(
        UUID uniqueId,
        String player,
        String client,
        PlayerStats stats,
        CheckInfo check,
        String reason,
        int level,
        int raised,
        String details) {

    public static final EventType<Violation> FLAG = type("flag");
    public static final EventType<Violation> ALERT = type("alert");

    private static EventType<Violation> type(String name) {
        return EventType.of(
                name,
                Field.text("check", violation -> violation.check().configName()),
                Field.number("level", Violation::level),
                Field.number("raised", Violation::raised),
                Field.text("reason", Violation::reason),
                Field.text("details", Violation::details));
    }

    public String reasonAndDetails() {
        if (reason.isEmpty()) {
            return details;
        }
        return details.isEmpty() ? reason : reason + ": " + details;
    }
}
