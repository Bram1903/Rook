/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click;

public enum ClickTarget {
    OUTSIDE_SCREEN,
    EMPTY_SPACE,
    SLOT,
    IMPOSSIBLE;

    private static final int OUTSIDE_SCREEN_NUMBER = -999; // AbstractContainerScreen.hasClickedOutside
    private static final int EMPTY_SPACE_NUMBER = -1; // AbstractContainerScreen.mouseReleased over no slot

    public static ClickTarget of(int slot) {
        if (slot >= 0) {
            return SLOT;
        }
        return switch (slot) {
            case OUTSIDE_SCREEN_NUMBER -> OUTSIDE_SCREEN;
            case EMPTY_SPACE_NUMBER -> EMPTY_SPACE;
            default -> IMPOSSIBLE;
        };
    }
}
