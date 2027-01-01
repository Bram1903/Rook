/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.position;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.world.collision.BlockCollision;
import lombok.Getter;

// Entity.checkFallDamage, resetFallDistance, of the moves the engine accepted
public final class AcceptedFall {

    @Getter
    private double fallen;

    public void start(double fallen) {
        this.fallen = fallen;
    }

    public void add(Tick tick) {
        double moved = tick.movedY();
        fallen = moved > 0.0 || resets(tick) ? 0.0 : fallen - moved;
    }

    private static boolean resets(Tick tick) {
        BlockCollision collision = tick.collision();
        return tick.current().onGround()
                || tick.spin().spinning()
                || tick.flight().flying().or(tick.flight().fallFlying()).canBeTrue()
                || tick.effects().slowFalling().canBeTrue()
                || tick.effects().levitation().max() >= 0.0
                || collision.water().touches().or(collision.lava().touches()).canBeTrue()
                || collision
                        .climbable()
                        .before()
                        .or(collision.climbable().after())
                        .canBeTrue()
                || collision.inside().stuck().or(collision.inside().honey()).canBeTrue()
                || collision.inside().fallReset().canBeTrue();
    }
}
