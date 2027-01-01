/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.sprint;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.player.TickSprint;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;

// LocalPlayer.aiStep starts a sprint that a wall stops within the same tick, with no packet of either. Where the server
// wrote the modifier behind the stop before it, LivingEntity.setSprinting takes that off again
public final class WallSprint {

    private final SplitState<TriState> modifier;

    public WallSprint(SplitState<TriState> modifier) {
        this.modifier = modifier;
    }

    public void applyTo(Tick tick) {
        TickSprint sprint = tick.sprint();
        boolean mayStart = sprint.sprinting().canBeFalse() && tick.keys().mayHoldForward();
        if (sprint.stoppedByWall() && mayStart && sprint.modifier().isTrue()) {
            modifier.setByClient(TriState.UNKNOWN);
            sprint.modifier(TriState.UNKNOWN);
        }
    }
}
