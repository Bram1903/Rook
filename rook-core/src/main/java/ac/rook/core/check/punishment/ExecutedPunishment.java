/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.punishment;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

public record ExecutedPunishment(PunishmentType type, String run, boolean clears) {

    public static final EventType<ExecutedPunishment> TYPE = EventType.of(
            "punished",
            Field.text("type", punishment -> punishment.type().name()),
            Field.text("run", ExecutedPunishment::run),
            Field.bool("clears", ExecutedPunishment::clears));
}
