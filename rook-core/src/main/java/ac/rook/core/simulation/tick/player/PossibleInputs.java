/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.player;

import ac.rook.core.state.PossibleValues;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.player.input.Input;

import java.util.Arrays;

public final class PossibleInputs implements PossibleValues<Input> {

    private Input[] inputs = {Input.EMPTY, null};
    private int count = 1;

    @Override
    public int possibleCount() {
        return count;
    }

    @Override
    public Input possible(int index) {
        return inputs[index];
    }

    public PossibleInputs clear() {
        count = 0;
        return this;
    }

    public PossibleInputs add(Input input) {
        if (count == inputs.length) {
            inputs = Arrays.copyOf(inputs, count * 2);
        }
        inputs[count++] = input;
        return this;
    }

    public PossibleInputs set(PossibleInputs other) {
        clear();
        for (int index = 0; index < other.count; index++) {
            add(other.inputs[index]);
        }
        return this;
    }

    public boolean holds(Input input) {
        return any(Input::equals, input);
    }

    public TriState shift() {
        boolean mayHold = mayHoldShift();
        return mayHold && mayReleaseShift() ? TriState.UNKNOWN : TriState.of(mayHold);
    }

    public boolean mayHoldShift() {
        return any(Input::shift);
    }

    public boolean mayReleaseShift() {
        return !all(Input::shift);
    }

    public boolean mayHoldForward() {
        return any(Input::forwardImpulse);
    }

    public boolean mayHoldJump() {
        return any(Input::jump);
    }

    public boolean mayReleaseJump() {
        return !all(Input::jump);
    }
}
