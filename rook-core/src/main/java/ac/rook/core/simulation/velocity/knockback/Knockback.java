/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.knockback;

import ac.rook.core.math.Area;
import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

@Getter
public final class Knockback {

    public enum Kind {
        SET("a velocity"),
        ADD("an explosion's push"),
        BOAT_LAUNCH("a bubble column's launch"),
        HOOK_PULL("a hook's pull"),
        RAVAGER_ROAR("a ravager's roar"),
        SPECTATOR("a spectator's stop");

        private final String description;

        Kind(String description) {
            this.description = description;
        }

        public String description() {
            return description;
        }
    }

    private final Area motion = new Area();
    private final Area source = new Area();
    private final Area hook = new Area();

    private long number;
    private Kind kind = Kind.ADD;
    private TriState applied = TriState.FALSE;

    @Setter
    private long sentAt;

    public Knockback set(long number, Kind kind, TriState applied) {
        this.number = number;
        this.kind = kind;
        this.applied = applied;
        motion.set(0.0, 0.0, 0.0);
        return this;
    }
}
