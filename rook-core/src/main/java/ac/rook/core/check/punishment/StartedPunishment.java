/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.punishment;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

public record StartedPunishment(String check, int level, String run, boolean disconnect) {

    public static final EventType<StartedPunishment> TYPE = EventType.of(
            "punish",
            Field.text("check", StartedPunishment::check),
            Field.number("level", StartedPunishment::level),
            Field.text("run", StartedPunishment::run),
            Field.bool("disconnect", StartedPunishment::disconnect));
}
