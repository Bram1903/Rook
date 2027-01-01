/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.input;

import ac.rook.core.math.Span;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.core.simulation.input.horizontal.ApplyInput;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.use.UseEffects;

public final class ItemUseSpeed {

    private final UsingItem usingItem;
    private final boolean dependsOnItem;

    public ItemUseSpeed(UsingItem usingItem, Protocol protocol) {
        this.usingItem = usingItem;
        this.dependsOnItem = protocol.isAtLeast(Release.V1_21_11);
    }

    public void applyTo(Span speed) {
        if (!dependsOnItem) {
            speed.set(ApplyInput.USING_ITEM_SPEED_FACTOR);
            return;
        }
        speed.clear();
        for (int index = 0; index < usingItem.possibleCount(); index++) {
            SlotContents stacks = usingItem.handInUse(index);
            for (int each = 0; stacks != null && each < stacks.possibleCount(); each++) {
                speed.include(of(stacks.possible(each)));
            }
            // LocalPlayer.itemUseSpeedMultiplier reads the stack in use. A drop left it empty, and where the use is not
            // certain it may be of another slot or hand
            if (stacks != null
                    && (stacks.predicted() || usingItem.possible(index).using().isUnknown())) {
                speed.include(ApplyInput.USING_ITEM_SPEED_FACTOR);
            }
        }
        if (speed.isEmpty()) {
            speed.set(ApplyInput.USING_ITEM_SPEED_FACTOR);
        }
    }

    private static float of(ItemStack stack) {
        UseEffects effects = stack.get(DataComponentType.USE_EFFECTS);
        return effects == null ? ApplyInput.USING_ITEM_SPEED_FACTOR : effects.speedMultiplier();
    }
}
