/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel.fluid;

import ac.rook.core.math.Span;
import ac.rook.core.math.ViewVector;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.rotation.Sine;

public final class SwimPitch {

    private static final double STEEP = -0.2; // Player.travel
    private static final double STEEP_PULL = 0.085; // Player.travel
    private static final double PULL = 0.06; // Player.travel

    private final ViewVector look;

    public SwimPitch(Sine sine) {
        this.look = new ViewVector(sine);
    }

    public void apply(Tick tick, Branch branch) {
        if (!branch.swimming()) {
            return;
        }
        double lookY =
                look.calculate(tick.current().pitch(), tick.current().yaw()).y();
        TriState pulls = lookY <= 0.0 || branch.keys().jump()
                ? TriState.TRUE
                : tick.collision().fluidAbove();
        if (pulls.isFalse()) {
            return;
        }
        double pull = lookY < STEEP ? STEEP_PULL : PULL;
        Span y = branch.movement().y();
        double min = y.min() + (lookY - y.min()) * pull;
        double max = y.max() + (lookY - y.max()) * pull;
        if (pulls.isTrue()) {
            y.set(min, max);
        } else {
            y.include(min).include(max);
        }
    }
}
