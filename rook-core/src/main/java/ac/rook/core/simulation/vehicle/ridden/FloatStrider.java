/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.ridden;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.MoveResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

public final class FloatStrider {

    private static final double STABLE_LAVA = 0.5 - 1.0E-5F; // LiquidBlock.SHAPE_STABLE, EntityCollisionContext.isAbove
    private static final double SLOWDOWN = 0.5; // Strider.floatStrider
    public static final double RISE = 0.05; // Strider.floatStrider

    private final Area floated = new Area();

    public void landInLava(Tick tick, MoveResult move) {
        if (tick.putOnLava() && move.mayFallFully(tick)) {
            move.motion().y().include(tick.movedY());
        }
    }

    public void apply(Tick tick, Area velocity) {
        double maxLava = Math.max(
                tick.previous().y() + tick.collision().lava().height().max(),
                tick.current().y()
                        + tick.collision().fluidsAfter().lava().height().max());
        apply(tick.collision().lavaAtTickEnd().and(floatsAt(tick.current().y(), maxLava)), velocity);
    }

    public void apply(TriState floats, Area velocity) {
        if (floats.isFalse()) {
            return;
        }
        floated.set(velocity);
        floated.x().multiply(SLOWDOWN);
        floated.y().multiply(SLOWDOWN).add(RISE, RISE);
        floated.z().multiply(SLOWDOWN);
        if (floats.isTrue()) {
            velocity.set(floated);
        } else {
            velocity.include(floated);
        }
    }

    public static TriState floatsAt(double feet, double maxLava) {
        double block = Math.floor(feet);
        if (feet - block <= STABLE_LAVA) {
            return TriState.TRUE;
        }
        return maxLava > block + 1.0 ? TriState.UNKNOWN : TriState.FALSE;
    }
}
