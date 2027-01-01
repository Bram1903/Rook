/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.recorded;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

public record ServerHit(boolean attacker, int other, double damage, double strength, boolean cancelled) {

    public static final EventType<ServerHit> TYPE = EventType.of(
            "hit",
            Field.text("role", hit -> hit.attacker() ? "attacker" : "target"),
            Field.number("other", ServerHit::other),
            Field.decimal("damage", ServerHit::damage),
            Field.decimal("strength", ServerHit::strength),
            Field.bool("cancelled", ServerHit::cancelled));
}
