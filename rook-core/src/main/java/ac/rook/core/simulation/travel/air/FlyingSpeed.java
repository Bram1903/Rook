/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel.air;

import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;

public final class FlyingSpeed {

    public static final float SPRINTING_AIR_SPEED = 0.025999999F; // Player.getFlyingSpeed
    public static final float SPRINTING_FLIGHT = 2.0F; // Player.getFlyingSpeed, while abilities.flying
    private static final float AIR_SPEED = 0.02F; // Player.getFlyingSpeed
    private static final float RIDDEN_SPEED_FACTOR = 0.1F; // LivingEntity.getFlyingSpeed, a player in control

    float min(Tick tick, Branch branch) {
        if (tick.mover().ridden()) {
            return (float) tick.attributes().movementSpeed().min() * RIDDEN_SPEED_FACTOR;
        }
        return of(branch, (float) tick.flight().flyingSpeed().min());
    }

    float max(Tick tick, Branch branch) {
        if (tick.mover().ridden()) {
            return (float) tick.attributes().movementSpeed().max() * RIDDEN_SPEED_FACTOR;
        }
        return of(branch, (float) tick.flight().flyingSpeed().max());
    }

    private static float of(Branch branch, float flyingSpeed) {
        if (branch.flying()) {
            return branch.sprinting() ? flyingSpeed * SPRINTING_FLIGHT : flyingSpeed;
        }
        return branch.sprinting() ? SPRINTING_AIR_SPEED : AIR_SPEED;
    }
}
