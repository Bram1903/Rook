/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.input.vertical;

import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;

public final class JumpDelay {

    private static final int JUMP_DELAY = 10; // LivingEntity.aiStep, noJumpDelay

    private int minDelay;
    private boolean rode;

    public void countDown(Tick tick) {
        // a vehicle moves by the keys of the tick before, while LivingEntity.aiStep of its rider has those of the tick
        boolean released = rode && tick.previousKeys().mayReleaseJump();
        minDelay = tick.spawn().firstTick() || released ? 0 : Math.max(0, minDelay - 1);
        tick.minJumpDelay(minDelay);
    }

    public void update(Tick tick, SimulationResult result) {
        rode = tick.mover().vehicle();
        boolean simulated = result.checked() && !rode;
        minDelay = simulated ? minAfter(result) : minAfter(tick);
    }

    private int minAfter(SimulationResult result) {
        if (result.hasOffset()) {
            return minAfter(result.branch(result.nearest()));
        }
        int minimum = JUMP_DELAY;
        for (int index = 0; index < result.branchCount(); index++) {
            Branch branch = result.branch(index);
            if (branch.fits()) {
                minimum = Math.min(minimum, minAfter(branch));
            }
        }
        return minimum;
    }

    private int minAfter(Branch branch) {
        if (!branch.keys().jump() || branch.flying() || branch.hidden()) {
            return 0;
        }
        return branch.jumps() ? JUMP_DELAY : minDelay;
    }

    private int minAfter(Tick tick) {
        return tick.keys().mayReleaseJump() || tick.flight().flying().canBeTrue() ? 0 : minDelay;
    }
}
