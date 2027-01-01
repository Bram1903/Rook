/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.input;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.player.input.Input;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.StringJoiner;
import java.util.function.Predicate;

public final class Keys {

    private static final int INPUTS_PER_TICK = 1; // LocalPlayer.tick

    @Getter(AccessLevel.PACKAGE)
    private final SplitState<Input> lastSent;

    @Getter
    private TriState inputRepeated = TriState.FALSE;

    @Getter
    private int inputsThisTick;

    public Keys(Transactions transactions) {
        this.lastSent = transactions.splitState(Input.EMPTY);
    }

    public TriState down(Predicate<Input> key) {
        return lastSent.matches(key);
    }

    public Input down() {
        return lastSent.newest();
    }

    public boolean movementKeyDown() {
        return down(Input::forward).isTrue()
                || down(Input::backward).isTrue()
                || down(Input::left).isTrue()
                || down(Input::right).isTrue();
    }

    public String movementKeys() {
        Input keys = lastSent.possible(0);
        StringJoiner down = new StringJoiner(", ", "keys ", "");
        if (keys.forward()) {
            down.add("forward");
        }
        if (keys.backward()) {
            down.add("back");
        }
        if (keys.left()) {
            down.add("left");
        }
        if (keys.right()) {
            down.add("right");
        }
        return down.toString();
    }

    public int possibleCount() {
        return lastSent.possibleCount();
    }

    public Input possible(int index) {
        return lastSent.possible(index);
    }

    public boolean inputOverLimit() {
        return inputsThisTick > INPUTS_PER_TICK;
    }

    void inputSent(TriState repeated) {
        inputRepeated = repeated;
        inputsThisTick++;
    }

    void tickEnd() {
        inputsThisTick = 0;
    }
}
