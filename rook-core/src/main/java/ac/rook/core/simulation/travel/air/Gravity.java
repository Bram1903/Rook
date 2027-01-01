/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel.air;

import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

public final class Gravity {

    private static final double LEVITATION_PER_LEVEL = 0.05; // LivingEntity.travelInAir
    private static final double LEVITATION_PULL = 0.2; // LivingEntity.travelInAir

    private final Span pulled = new Span();

    // LivingEntity.getEffectiveGravity reads the movement the travel left, which a climb up is not yet in
    public void apply(Tick tick, Span velocityY, Span movementY) {
        pulled.clear();
        Span levitation = tick.effects().levitation();
        if (levitation.min() < 0.0) {
            fall(tick, velocityY);
            climb(tick, velocityY, movementY);
        }
        if (levitation.max() >= 0.0) {
            levitate(Math.max(levitation.min(), 0.0), levitation.max(), velocityY);
        }
        velocityY.set(pulled);
    }

    private void fall(Tick tick, Span velocityY) {
        Span gravity = tick.attributes().gravity();
        if (velocityY.min() <= 0.0) {
            double minFalling = EffectiveGravity.min(tick, TriState.TRUE);
            double maxFalling = EffectiveGravity.max(tick, TriState.TRUE);
            pulled.include(velocityY.min() - maxFalling).include(Math.min(velocityY.max(), 0.0) - minFalling);
        }
        if (velocityY.max() > 0.0) {
            pulled.include(Math.max(velocityY.min(), 0.0) - gravity.max()).include(velocityY.max() - gravity.min());
        }
    }

    private void climb(Tick tick, Span velocityY, Span movementY) {
        boolean climbs =
                velocityY.max() > 0.0 && (velocityY.min() != movementY.min() || velocityY.max() != movementY.max());
        if (climbs && movementY.max() <= 0.0) {
            pulled.clear();
        }
        if (climbs && movementY.min() <= 0.0) {
            pulled.include(velocityY.max() - EffectiveGravity.max(tick, TriState.TRUE))
                    .include(velocityY.max() - EffectiveGravity.min(tick, TriState.TRUE));
            if (velocityY.min() <= 0.0) {
                fall(tick, velocityY);
            }
        }
    }

    private void levitate(double minAmplifier, double maxAmplifier, Span velocityY) {
        double min = velocityY.min() + (LEVITATION_PER_LEVEL * (minAmplifier + 1) - velocityY.min()) * LEVITATION_PULL;
        double max = velocityY.max() + (LEVITATION_PER_LEVEL * (maxAmplifier + 1) - velocityY.max()) * LEVITATION_PULL;
        pulled.include(min).include(max);
    }

    public static double maxLevitation(Tick tick) {
        return LEVITATION_PER_LEVEL
                * LEVITATION_PULL
                * (tick.effects().levitation().max() + 1.0);
    }
}
