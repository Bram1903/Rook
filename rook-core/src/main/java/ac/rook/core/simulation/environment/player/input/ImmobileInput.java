/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.input;

import ac.rook.core.simulation.tick.player.PossibleInputs;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.player.input.Input;

// LivingEntity.aiStep, isImmobile
public final class ImmobileInput {

    private final PossibleInputs mobile = new PossibleInputs();

    public void applyTo(PossibleInputs keys, TriState immobile) {
        if (immobile.isFalse()) {
            return;
        }
        mobile.set(keys);
        if (immobile.isTrue()) {
            keys.clear();
        }
        for (int index = 0; index < mobile.possibleCount(); index++) {
            Input still = mobile.possible(index)
                    .withForward(false)
                    .withBackward(false)
                    .withLeft(false)
                    .withRight(false)
                    .withJump(false);
            if (!keys.holds(still)) {
                keys.add(still);
            }
        }
    }
}
