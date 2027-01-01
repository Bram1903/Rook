/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle.mount;

import ac.rook.core.math.Span;
import ac.rook.core.player.replica.vehicle.mount.state.StriderState;
import ac.rook.core.simulation.environment.ground.LavaUnderfoot;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

final class StriderSuffocation {

    private static final double SUFFOCATING_SPEED = 1.0 + -0.34F; // Strider.SUFFOCATING_MODIFIER, of the base
    private static final float SUFFOCATE_STEERING = 0.35F; // Strider.getRiddenSpeed
    private static final float STEERING = 0.55F; // Strider.getRiddenSpeed

    private final LavaUnderfoot lava;
    private TriState wasInLava = TriState.UNKNOWN;

    StriderSuffocation(LavaUnderfoot lava) {
        this.lava = lava;
    }

    void start() {
        wasInLava = TriState.UNKNOWN;
    }

    void uncontrolled(Tick tick) {
        wasInLava = tick.vehicle().uncontrolledMount().fluids().lava().touches();
    }

    void applySpeed(Tick tick, StriderState strider, Span boost) {
        TriState sent = strider.suffocating().is(true);
        TriState ticked = lava.atFeet(tick.previous())
                .or(tick.collision().ground().onLavaBefore())
                .or(wasInLava)
                .not();
        TriState suffocating = ticked == sent ? sent : TriState.UNKNOWN;
        Span attribute = tick.vehicle().ridden().speedAttribute();
        Span speed = tick.attributes().movementSpeed().clear();
        if (suffocating.canBeTrue()) {
            include(speed, attribute, SUFFOCATING_SPEED * SUFFOCATE_STEERING, boost);
        }
        if (suffocating.canBeFalse()) {
            include(speed, attribute, STEERING, boost);
        }
        wasInLava = tick.collision().lavaAtTickEnd();
    }

    private static void include(Span speed, Span attribute, double steering, Span boost) {
        speed.include(attribute.min() * steering * boost.min()).include(attribute.max() * steering * boost.max());
    }
}
