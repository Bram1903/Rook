/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig.progress;

import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

final class DigTool {

    @Getter(AccessLevel.PACKAGE)
    private final List<ItemStack> stacks = new ArrayList<>();

    private boolean spent;

    void start(SlotContents selected) {
        spent = false;
        set(selected);
    }

    void copy(DigTool other) {
        stacks.clear();
        for (int index = 0; index < other.stacks.size(); index++) {
            stacks.add(other.stacks.get(index));
        }
        spent = other.spent;
    }

    // MultiPlayerGameMode.destroyingItem is the stack in the hand itself, so the dig goes on once a throw or a use
    // empties it
    void spend() {
        spent = true;
    }

    void updateSpent(SlotContents selected) {
        if (spent && selected.isEmpty().isTrue()) {
            set(selected);
        }
    }

    private void set(SlotContents selected) {
        stacks.clear();
        add(selected);
    }

    void add(SlotContents selected) {
        for (int index = 0; index < selected.possibleCount(); index++) {
            addIfAbsent(selected.possible(index));
        }
        if (selected.predicted()) {
            addIfAbsent(ItemStack.EMPTY);
        }
    }

    private void addIfAbsent(ItemStack stack) {
        if (!stacks.contains(stack)) {
            stacks.add(stack);
        }
    }

    TriState sameItemAs(SlotContents selected) {
        if (selected.predicted() || spent && selected.isEmpty().canBeTrue()) {
            return TriState.UNKNOWN;
        }
        int same = 0;
        boolean repaired = false;
        for (int index = 0; index < selected.possibleCount(); index++) {
            ItemStack stack = selected.possible(index);
            if (started(stack)) {
                same++;
            } else {
                repaired |= startedDamaged(stack);
            }
        }
        if (same == 0) {
            return repaired ? TriState.UNKNOWN : TriState.FALSE;
        }
        return same == selected.possibleCount() ? TriState.TRUE : TriState.UNKNOWN;
    }

    // MultiPlayerGameMode.sameDestroyTarget starts again as Mending repairs the tool, which is MC-176559. A client that
    // has it fixed goes on
    private boolean startedDamaged(ItemStack stack) {
        ItemStack undamaged = stack.with(DataComponentType.DAMAGE, 0);
        for (ItemStack other : stacks) {
            if (other.has(DataComponentType.DAMAGE)
                    && other.with(DataComponentType.DAMAGE, 0).isSameItemSameComponents(undamaged)) {
                return true;
            }
        }
        return false;
    }

    private boolean started(ItemStack stack) {
        for (ItemStack other : stacks) {
            if (other.isSameItemSameComponents(stack)) {
                return true;
            }
        }
        return false;
    }
}
