/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.data;

import ac.rook.protocol.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public record PotDecorations(
        @Nullable ItemStack back,
        @Nullable ItemStack left,
        @Nullable ItemStack right,
        @Nullable ItemStack front) {
    public PotDecorations withLeft(@Nullable ItemStack left) {
        return new PotDecorations(back, left, right, front);
    }

    public PotDecorations withRight(@Nullable ItemStack right) {
        return new PotDecorations(back, left, right, front);
    }
}
