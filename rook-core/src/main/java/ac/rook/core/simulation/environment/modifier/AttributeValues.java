/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.modifier;

import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.modifier.MovementAttributes;
import ac.rook.core.state.PossibleState;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.world.entity.Attribute;

import java.util.Comparator;
import java.util.function.Function;

public final class AttributeValues {

    private static final Comparator<Double> DOUBLES = Comparator.naturalOrder();

    private final Function<Attribute, SplitState<Double>> values;

    public AttributeValues(Function<Attribute, SplitState<Double>> values) {
        this.values = values;
    }

    public void applyTo(MovementAttributes attributes) {
        apply(Attribute.MOVEMENT_SPEED, attributes.movementSpeed());
        apply(Attribute.JUMP_STRENGTH, attributes.jumpStrength());
        apply(Attribute.GRAVITY, attributes.gravity());
        apply(Attribute.STEP_HEIGHT, attributes.stepHeight());
        apply(Attribute.MOVEMENT_EFFICIENCY, attributes.movementEfficiency());
        apply(Attribute.WATER_MOVEMENT_EFFICIENCY, attributes.waterMovementEfficiency());
        apply(Attribute.FRICTION_MODIFIER, attributes.frictionModifier().set(1.0));
        apply(Attribute.AIR_DRAG_MODIFIER, attributes.airDragModifier().set(1.0));
        apply(Attribute.BOUNCINESS, attributes.bounciness().set(0.0));
    }

    public void apply(Attribute attribute, Span into) {
        SplitState<Double> value = values.apply(attribute);
        if (!value.newest().isNaN()) {
            PossibleState.span(value, DOUBLES, into);
        }
    }
}
