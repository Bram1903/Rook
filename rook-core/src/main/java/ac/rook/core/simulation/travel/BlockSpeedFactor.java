/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

public final class BlockSpeedFactor {

    private final Area gliding = new Area();

    // Player.getBlockSpeedFactor, a glider in a fluid is not slowed
    public void apply(Tick tick, TriState fallFlying, Area velocity) {
        if (fallFlying.isTrue()) {
            return;
        }
        if (fallFlying.isFalse()) {
            apply(tick, velocity);
            return;
        }
        gliding.set(velocity);
        apply(tick, velocity);
        velocity.include(gliding);
    }

    public void apply(Tick tick, Area velocity) {
        Span speedFactor = tick.collision().ground().speed();
        float min = min(tick, speedFactor);
        float max = max(tick, speedFactor);
        velocity.x().multiply(min, max);
        velocity.z().multiply(min, max);
    }

    public float minBeforeMove(Tick tick) {
        return min(tick, tick.collision().ground().speedBefore());
    }

    public float maxBeforeMove(Tick tick) {
        return max(tick, tick.collision().ground().speedBefore());
    }

    private static float min(Tick tick, Span speedFactor) {
        return lerp((float) tick.attributes().movementEfficiency().min(), (float) speedFactor.min());
    }

    private static float max(Tick tick, Span speedFactor) {
        return lerp((float) tick.attributes().movementEfficiency().max(), (float) speedFactor.max());
    }

    private static float lerp(float delta, float start) {
        return start + delta * (1.0F - start);
    }
}
