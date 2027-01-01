/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click.stack;

import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentPatch;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

// AbstractContainerMenu.doClick moves stacks between the slot clicked, the cursor and the slot swapped with, so what
// a click leaves in a slot is one of theirs or the slot's own
public final class MovedStacks {
    // the largest menu shows 90 slots beside the cursor and the off hand, so more different stacks were never all there
    public static final int MAX_DIFFERENT = 96;
    private static final int NOT_OF_TYPE = -1;

    private final @Nullable Slot clicked;
    private final Slot carried;
    private final @Nullable Slot swapped;
    private final Map<ItemType, OfType> byType = new HashMap<>(2);
    private @Nullable MatchingStacks last;

    public MovedStacks(@Nullable Slot clicked, Slot carried, @Nullable Slot swapped) {
        this.clicked = clicked;
        this.carried = carried;
        this.swapped = swapped;
    }

    List<ItemStack> of(ItemType type) {
        return byType.computeIfAbsent(type, OfType::new).moved;
    }

    MatchingStacks matching(Slot slot, HashedStack sent, List<ItemStack> transferred) {
        OfType ofType = byType.computeIfAbsent(sent.type(), OfType::new);
        boolean moves = slot == clicked || slot == carried || slot == swapped;
        List<ItemStack> stacks = moves ? ofType.moved : ofType.with(slot);
        boolean alike = transferred.isEmpty() && stacks.size() == ofType.moved.size();
        if (alike && last != null && last.sent().equals(sent)) {
            return last;
        }
        MatchingStacks known = new MatchingStacks(sent);
        known.include(transferred);
        if (known.matching().isEmpty() || !known.exact()) {
            known.include(stacks);
        }
        last = alike ? known : last;
        return known;
    }

    public static boolean contains(List<ItemStack> stacks, ItemStack stack) {
        return indexOfSame(stacks, stack) >= 0;
    }

    // copies of a stack share its patch, which takes no comparison
    private static int indexOfSame(List<ItemStack> stacks, ItemStack stack) {
        for (int index = 0; index < stacks.size(); index++) {
            ItemStack other = stacks.get(index);
            if (other.patch() == stack.patch() && other.type().equals(stack.type())
                    || other.isSameItemSameComponents(stack)) {
                return index;
            }
        }
        return -1;
    }

    private final class OfType {
        private final ItemType type;
        private final List<ItemStack> different = new ArrayList<>(2);
        private final Map<DataComponentPatch, Integer> numbers = new IdentityHashMap<>(4);
        private final List<ItemStack> moved;

        OfType(ItemType type) {
            this.type = type;
            include(swapped);
            include(carried);
            include(clicked);
            moved = List.copyOf(different);
        }

        private void include(@Nullable Slot slot) {
            for (int index = 0; slot != null && index < slot.possibleCount(); index++) {
                ItemStack stack = slot.possible(index);
                if (stack.type().equals(type) && different.size() <= MAX_DIFFERENT) {
                    number(stack);
                }
            }
        }

        List<ItemStack> with(Slot slot) {
            List<ItemStack> stacks = moved;
            BitSet added = null;
            for (int index = 0; index < slot.possibleCount() && stacks.size() <= MAX_DIFFERENT; index++) {
                ItemStack stack = slot.possible(index);
                int number = stack.type().equals(type) ? number(stack) : NOT_OF_TYPE;
                if (number < moved.size()) {
                    continue;
                }
                if (added == null) {
                    added = new BitSet();
                    stacks = new ArrayList<>(moved);
                }
                if (!added.get(number)) {
                    added.set(number);
                    stacks.add(different.get(number));
                }
            }
            return stacks;
        }

        private int number(ItemStack stack) {
            return numbers.computeIfAbsent(stack.patch(), patch -> {
                int same = indexOfSame(different, stack);
                if (same < 0) {
                    different.add(stack);
                }
                return same < 0 ? different.size() - 1 : same;
            });
        }
    }
}
