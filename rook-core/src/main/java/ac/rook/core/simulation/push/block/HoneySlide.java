/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.block;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.push.fluid.PlayerCurrent;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.Mover;

public final class HoneySlide {

    private static final double GRAVITY = 0.08; // HoneyBlock.getOldDeltaY and getNewDeltaY
    private static final float DRAG = 0.98F; // HoneyBlock.getOldDeltaY and getNewDeltaY
    private static final double SLIDE_THRESHOLD = -0.08; // HoneyBlock.isSlidingDown
    private static final double SLIDE_SPEED = -0.05; // HoneyBlock.doSlideMovement

    public void widen(Tick tick, Area velocity) {
        if (tick.collision().inside().honey().isFalse() || onGround(tick)) {
            return;
        }
        Span y = velocity.y();
        // LivingEntity.checkFallDamage, where water the move ends in pushes ahead of the slide
        double pushed = tick.collision().fluidsAfter().water().mayFlow() ? PlayerCurrent.WATER_FLOW_SCALE : 0.0;
        if (y.min() / DRAG + GRAVITY - pushed >= SLIDE_THRESHOLD) {
            return;
        }
        y.include((SLIDE_SPEED - GRAVITY) * DRAG);
        velocity.x().include(0.0);
        velocity.z().include(0.0);
    }

    // Strider.floatStrider puts it on the ground behind its slide
    private static boolean onGround(Tick tick) {
        boolean floats = tick.mover() == Mover.STRIDER
                && tick.collision().lavaAtTickEnd().canBeTrue();
        return tick.current().onGround() && !floats;
    }
}
