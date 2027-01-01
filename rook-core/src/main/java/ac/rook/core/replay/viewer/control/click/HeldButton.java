/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.control.click;

// a client goes on using or hitting while the button stays down
final class HeldButton {

    private static final int PRESSED_AGAIN_TICKS = 5; // Minecraft.startUseItem uses again every 4 ticks

    private int ticksSincePress = PRESSED_AGAIN_TICKS;

    boolean press() {
        boolean wasUp = ticksSincePress >= PRESSED_AGAIN_TICKS;
        ticksSincePress = 0;
        return wasUp;
    }

    void tickEnd() {
        ticksSincePress++;
    }

    boolean pressedThisTick() {
        return ticksSincePress == 0;
    }
}
