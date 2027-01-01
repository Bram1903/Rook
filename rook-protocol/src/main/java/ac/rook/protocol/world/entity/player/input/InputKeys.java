/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.player.input;

public final class InputKeys {
    public static final int FORWARD = 1;
    public static final int BACKWARD = 1 << 1;
    public static final int LEFT = 1 << 2;
    public static final int RIGHT = 1 << 3;
    public static final int JUMP = 1 << 4;
    public static final int SHIFT = 1 << 5;
    public static final int SPRINT = 1 << 6;
    private static final int EVERY_KEY = (SPRINT << 1) - 1;

    private final Input[] byKeys = new Input[EVERY_KEY + 1];

    public InputKeys() {
        for (int keys = 0; keys < byKeys.length; keys++) {
            byKeys[keys] = Input.EMPTY
                    .withForward(isDown(keys, FORWARD))
                    .withBackward(isDown(keys, BACKWARD))
                    .withLeft(isDown(keys, LEFT))
                    .withRight(isDown(keys, RIGHT))
                    .withJump(isDown(keys, JUMP))
                    .withShift(isDown(keys, SHIFT))
                    .withSprint(isDown(keys, SPRINT));
        }
    }

    public Input input(long keys) {
        return byKeys[(int) (keys & EVERY_KEY)];
    }

    public int keys(Input input) {
        return (input.forward() ? FORWARD : 0)
                | (input.backward() ? BACKWARD : 0)
                | (input.left() ? LEFT : 0)
                | (input.right() ? RIGHT : 0)
                | (input.jump() ? JUMP : 0)
                | (input.shift() ? SHIFT : 0)
                | (input.sprint() ? SPRINT : 0);
    }

    private static boolean isDown(int keys, int key) {
        return (keys & key) != 0;
    }
}
