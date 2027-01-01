/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position.state;

import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;

public final class EnderDragonDeath {

    private static final double LIFT_PER_TICK = 0.1F; // EnderDragon.tickDeath
    private static final long NOT_DYING = Long.MAX_VALUE;

    private long dyingSince = NOT_DYING;

    public void update(EntityData data, long tick) {
        boolean dead = data.getFloatOr(LivingEntity.HEALTH, 1.0F) <= 0.0F;
        if (dead) {
            dyingSince = Math.min(dyingSince, tick);
        }
    }

    public boolean mayBeDying() {
        return dyingSince != NOT_DYING;
    }

    public double lift(long tick) {
        if (!mayBeDying()) {
            return 0.0;
        }
        long ticksDying = Math.max(0L, tick - dyingSince);
        return ticksDying * LIFT_PER_TICK;
    }
}
