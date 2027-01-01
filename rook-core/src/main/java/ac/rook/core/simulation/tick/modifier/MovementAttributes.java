/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.modifier;

import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class MovementAttributes {

    private static final Span UNMODIFIED = new Span(1.0);

    private final Span movementSpeed = new Span(0.1F);
    private final Span sneakingSpeed = new Span(0.3F);
    private final Span jumpStrength = new Span(0.42F);
    private final Span gravity = new Span(0.08);
    private final Span stepHeight = new Span(0.6F);
    private final Span movementEfficiency = new Span(0.0);
    private final Span waterMovementEfficiency = new Span(0.0);
    private final Span frictionModifier = new Span(1.0);
    private final Span airDragModifier = new Span(1.0);
    private final Span bounciness = new Span(0.0);

    // LivingEntity.computeModifiedFriction, which leaves it as it is
    public boolean defaultDrag() {
        return frictionModifier.sameAs(UNMODIFIED) && airDragModifier.sameAs(UNMODIFIED);
    }

    // Entity.getGravity
    public void noGravity(TriState noGravity) {
        if (noGravity.isTrue()) {
            gravity.set(0.0);
        } else if (noGravity.canBeTrue()) {
            gravity.include(0.0);
        }
    }
}
