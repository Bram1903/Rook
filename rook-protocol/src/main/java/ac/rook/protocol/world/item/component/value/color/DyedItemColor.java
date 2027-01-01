/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.color;

public record DyedItemColor(int rgb, boolean showInTooltip) {
    public static DyedItemColor of(int rgb) {
        return new DyedItemColor(rgb, true);
    }

    public DyedItemColor withShowInTooltip(boolean showInTooltip) {
        return new DyedItemColor(rgb, showInTooltip);
    }

    @Override
    public String toString() {
        return String.format("#%06X", rgb) + (showInTooltip ? "" : " hidden");
    }
}
