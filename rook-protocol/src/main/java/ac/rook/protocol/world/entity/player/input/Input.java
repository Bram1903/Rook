/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.player.input;

import org.jspecify.annotations.Nullable;

public final class Input {
    public static final Input EMPTY = new Input(0);

    private static final int FORWARD = 1;
    private static final int BACKWARD = 1 << 1;
    private static final int LEFT = 1 << 2;
    private static final int RIGHT = 1 << 3;
    private static final int JUMP = 1 << 4;
    private static final int SHIFT = 1 << 5;
    private static final int SPRINT = 1 << 6;

    private final int keys;

    private Input(int keys) {
        this.keys = keys;
    }

    public boolean forward() {
        return down(FORWARD);
    }

    public boolean backward() {
        return down(BACKWARD);
    }

    public boolean left() {
        return down(LEFT);
    }

    public boolean right() {
        return down(RIGHT);
    }

    public boolean jump() {
        return down(JUMP);
    }

    public boolean shift() {
        return down(SHIFT);
    }

    public boolean sprint() {
        return down(SPRINT);
    }

    // ClientInput.hasForwardImpulse
    public boolean forwardImpulse() {
        return forward() && !backward();
    }

    public Input withForward(boolean down) {
        return with(FORWARD, down);
    }

    public Input withBackward(boolean down) {
        return with(BACKWARD, down);
    }

    public Input withLeft(boolean down) {
        return with(LEFT, down);
    }

    public Input withRight(boolean down) {
        return with(RIGHT, down);
    }

    public Input withJump(boolean down) {
        return with(JUMP, down);
    }

    public Input withShift(boolean down) {
        return with(SHIFT, down);
    }

    public Input withSprint(boolean down) {
        return with(SPRINT, down);
    }

    private boolean down(int key) {
        return (keys & key) != 0;
    }

    private Input with(int key, boolean down) {
        int changed = down ? keys | key : keys & ~key;
        return changed == keys ? this : new Input(changed);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof Input input && input.keys == keys;
    }

    @Override
    public int hashCode() {
        return keys;
    }

    @Override
    public String toString() {
        return "Input[forward=" + forward() + ", backward=" + backward() + ", left=" + left() + ", right=" + right()
                + ", jump=" + jump() + ", shift=" + shift() + ", sprint=" + sprint() + "]";
    }
}
