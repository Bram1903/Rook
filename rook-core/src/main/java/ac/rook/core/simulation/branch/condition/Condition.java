/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.branch.condition;

public enum Condition {
    CROUCHING,
    USING_ITEM,
    SPRINTING,
    SPRINT_SPEED,
    JUMPS,
    ATTACK_SLOWED,
    LAUNCHES,
    FLYING,
    FALL_FLYING,
    IN_WATER,
    IN_LAVA,
    SWIMMING,
    SWIMS_UP,
    STUCK,
    SLIPPERY,
    PUSHED_OUT,
    PUSHED_BEFORE_TRAVEL,
    PUSHED_AFTER_TRAVEL,
    HIDDEN,
    OFF_GROUND;

    public int bit() {
        return 1 << ordinal();
    }

    public boolean in(int conditions) {
        return (conditions & bit()) != 0;
    }
}
