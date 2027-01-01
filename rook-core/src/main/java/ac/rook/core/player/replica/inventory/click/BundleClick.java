/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click;

import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.container.BundleContents;
import org.jspecify.annotations.Nullable;

import java.util.List;

// BundleItem.overrideStackedOnOther and overrideOtherStackedOnMe
final class BundleClick {

    private static final double NESTED_WEIGHT = 1.0 / 16.0; // BundleContents.BUNDLE_IN_BUNDLE_WEIGHT
    private static final double ROUNDING = 1.0E-6;

    private BundleClick() {}

    static boolean mayBeBundle(Slot slot) {
        return slot.mayHoldOther() || slot.any(BundleClick::isBundle);
    }

    static boolean certainlyBundle(Slot slot) {
        return !slot.mayHoldOther() && slot.all(BundleClick::isBundle);
    }

    static boolean isBundle(ItemStack stack) {
        return stack.has(DataComponentType.BUNDLE_CONTENTS);
    }

    // BundleContents.Mutable.getMaxAmountToAdd
    static int room(Slot bundle, ItemStack stack) {
        if (bundle.mayHoldOther()) {
            return stack.count();
        }
        int room = 0;
        for (int index = 0; index < bundle.possibleCount(); index++) {
            BundleContents contents = bundle.possible(index).get(DataComponentType.BUNDLE_CONTENTS);
            if (contents != null) {
                room = Math.max(room, room(contents, stack));
            }
        }
        return room;
    }

    static int room(BundleContents contents, ItemStack stack) {
        return (int) ((1.0 - weight(contents) + ROUNDING) / weight(stack));
    }

    private static double weight(BundleContents contents) {
        double weight = 0.0;
        List<ItemStack> items = contents.items();
        for (int index = 0; index < items.size() && weight <= 1.0 + ROUNDING; index++) {
            ItemStack stack = items.get(index);
            weight += weight(stack) * stack.count();
        }
        return weight;
    }

    private static double weight(ItemStack stack) {
        BundleContents contents = stack.get(DataComponentType.BUNDLE_CONTENTS);
        return contents == null ? 1.0 / SlotClick.maxStackSize(stack) : NESTED_WEIGHT + weight(contents);
    }

    static boolean mayTakeOut(Slot bundle, HashedStack taken) {
        return bundle.predicted()
                || bundle.any((sent, stack) -> contains(stack.get(DataComponentType.BUNDLE_CONTENTS), sent), taken);
    }

    private static boolean contains(@Nullable BundleContents contents, HashedStack taken) {
        return contents != null
                && contents.items().stream().anyMatch(stack -> stack.type().equals(taken.type()));
    }
}
