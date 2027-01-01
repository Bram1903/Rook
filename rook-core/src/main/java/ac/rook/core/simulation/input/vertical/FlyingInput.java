/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.input.vertical;

import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.world.entity.player.input.Input;

public final class FlyingInput {

    private static final float VERTICAL_FACTOR = 3.0F; // LocalPlayer.aiStep, inputYa * getFlyingSpeed() * 3.0F

    private final Jump jump;

    public FlyingInput(Jump jump) {
        this.jump = jump;
    }

    public void apply(Tick tick, Branch branch) {
        if (!branch.flying()) {
            return;
        }
        if (tick.flight().startedFlying() && branch.onGround()) {
            jump.jumpFromGround(tick, branch);
        }
        int inputYa = verticalInput(branch.keys());
        if (inputYa == 0) {
            return;
        }
        Span flyingSpeed = tick.flight().flyingSpeed();
        float first = inputYa * (float) flyingSpeed.min() * VERTICAL_FACTOR;
        float second = inputYa * (float) flyingSpeed.max() * VERTICAL_FACTOR;
        branch.movement().y().add(Math.min(first, second), Math.max(first, second));
    }

    private static int verticalInput(Input keys) {
        int inputYa = 0;
        if (keys.shift()) {
            inputYa--;
        }
        if (keys.jump()) {
            inputYa++;
        }
        return inputYa;
    }
}
