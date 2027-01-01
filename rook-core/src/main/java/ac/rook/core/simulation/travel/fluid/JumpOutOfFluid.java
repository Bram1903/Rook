/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.travel.fluid;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class JumpOutOfFluid {

    public static final float JUMP_OUT = 0.3F; // LivingEntity.jumpOutOfFluid
    private static final double STEP_OUT = 0.6F;

    private final boolean needsPush;

    public JumpOutOfFluid(Protocol protocol) {
        this.needsPush = protocol.isAtLeast(Release.V26_4);
    }

    public boolean mayApply(TriState horizontalCollision, boolean pushed) {
        return (pushed || !needsPush) && horizontalCollision.canBeTrue();
    }

    public boolean mayBeFree(Tick tick, Area velocity) {
        double feet = tick.previous().y() + STEP_OUT;
        Span start = tick.vehicle().interpolation().movement().y();
        Span putBack = tick.collision().putBack().y();
        return tick.collision()
                .fluidRows()
                .mayBeFree(
                        feet + start.min() + putBack.min() + velocity.y().min() - SentPosition.THRESHOLD,
                        feet + start.max() + putBack.max() + velocity.y().max() + SentPosition.THRESHOLD);
    }

    public void apply(Area velocity, Area into) {
        into.set(velocity).y().set(JUMP_OUT);
    }
}
