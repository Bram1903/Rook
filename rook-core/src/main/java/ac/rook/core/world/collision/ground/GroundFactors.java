/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.ground;

import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockFactors;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class GroundFactors {

    private final Span friction = new Span(BlockFactors.DEFAULT_FRICTION);

    @Getter(AccessLevel.NONE)
    private final Span minFriction = new Span(BlockFactors.DEFAULT_FRICTION);

    @Getter(AccessLevel.NONE)
    private final Span slipperyFriction = new Span().clear();

    private final Span jump = new Span(1.0);
    private final Span speedBefore = new Span(1.0);
    private final Span speed = new Span(1.0);
    private final Span bounce = new Span(0.0);
    private TriState slime = TriState.FALSE;
    private TriState onLavaBefore = TriState.FALSE;
    private TriState suppressesBounce = TriState.FALSE;

    public void clear() {
        friction.set(BlockFactors.DEFAULT_FRICTION);
        minFriction.set(BlockFactors.DEFAULT_FRICTION);
        slipperyFriction.clear();
        jump.set(1.0);
        speedBefore.set(1.0);
        speed.set(1.0);
        bounce.set(0.0);
        slime = TriState.FALSE;
        onLavaBefore = TriState.FALSE;
        suppressesBounce = TriState.FALSE;
    }

    public void beforeMove(BlockFactors factors) {
        friction.set(factors.friction());
        minFriction.set(factors.minFriction());
        slipperyFriction.set(factors.slipperyFriction());
        jump.set(factors.jumpFactor());
        speedBefore.set(factors.speedFactor());
    }

    public void afterMove(BlockFactors factors) {
        speed.set(factors.speedFactor());
        bounce.set(factors.bounce());
        slime = factors.slime();
        suppressesBounce = factors.suppressesBounce();
    }

    public TriState slippery() {
        return slipperyFriction.isEmpty() ? TriState.FALSE : TriState.UNKNOWN;
    }

    // LivingEntity.travelInAir takes both of the block below
    public Span friction(TriState slippery) {
        return switch (slippery) {
            case TRUE -> slipperyFriction;
            case FALSE -> minFriction;
            case UNKNOWN -> friction;
        };
    }
}
