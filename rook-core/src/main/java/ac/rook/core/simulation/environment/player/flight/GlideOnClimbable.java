/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.flight;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class GlideOnClimbable {

    private static final Release STOPS_GLIDE = Release.V1_21_5; // LivingEntity.travelFallFlying, stopFallFlying

    private final boolean stopsGlide;

    private boolean mayHaveStopped;

    public GlideOnClimbable(Protocol protocol) {
        this.stopsGlide = protocol.isAtLeast(STOPS_GLIDE);
    }

    public void applyTo(Tick tick) {
        boolean previouslyStopped = mayHaveStopped;
        boolean gliding = tick.flight().fallFlying().canBeTrue();
        boolean climbable = tick.collision().climbable().beforeGliding().canBeTrue();
        mayHaveStopped = stopsGlide && gliding && (previouslyStopped || climbable);
        if (mayHaveStopped) {
            tick.flight().fallFlying(TriState.UNKNOWN);
            // it reads its keys while it still glides, and stops behind the travel
            tick.pose().fallFlying(tick.pose().fallFlying().and(TriState.UNKNOWN));
        }
        if (mayHaveStopped || previouslyStopped) {
            tick.flight().wasFallFlying(tick.flight().wasFallFlying().and(TriState.UNKNOWN));
        }
    }
}
