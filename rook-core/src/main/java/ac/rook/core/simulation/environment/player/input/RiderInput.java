/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.input;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.player.PossibleInputs;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.player.input.Input;

// what a mount moves by, the input of the last tick of its rider. LocalPlayer.applyInput reads no key while the camera
// is another entity, and lets the input before it fade
public final class RiderInput {

    private final PossibleInputs keys = new PossibleInputs();
    private boolean fading;

    public void applyTo(Tick tick) {
        tick.keys().set(keys);
        tick.vehicle().fadingInput(fading);
    }

    public void tickEnd(PossibleInputs held, TriState otherCamera) {
        fading = otherCamera.canBeTrue();
        if (otherCamera.isFalse()) {
            keys.set(held);
            return;
        }
        for (int index = 0; otherCamera.isUnknown() && index < held.possibleCount(); index++) {
            Input input = held.possible(index);
            if (!keys.holds(input)) {
                keys.add(input);
            }
        }
    }
}
