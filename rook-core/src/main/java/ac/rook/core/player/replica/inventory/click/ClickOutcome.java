/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click;

import ac.rook.core.player.replica.inventory.slot.ContainerSlots;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

// What AbstractContainerMenu.doClick leaves where both stacks a click moves are known, whatever the client says of it
final class ClickOutcome {

    private final SlotClick click;
    private final Slot carried;
    private final Map<Slot, ItemStack> stacks = new IdentityHashMap<>(2);

    @Getter
    private boolean complete;

    ClickOutcome(SlotClick click, ContainerSlots menu) {
        this.click = click;
        this.carried = menu.carried();
    }

    void click() {
        ItemStack stack = known(click.clicked());
        if (stack == null || !click.follows(stack)) {
            return;
        }
        if (click.isPickup()) {
            pickUp(stack);
        } else if (click.isQuickMoveOfInventory()) {
            quickMove(stack);
        } else {
            swap(stack);
        }
    }

    void drag(ContainerClick packet, Drag drag) {
        int step = Drag.step(packet);
        if (step == ScreenClick.QUICK_CRAFT_END && Drag.type(packet) != ScreenClick.QUICK_CRAFT_CLONE) {
            divide(drag.passed(), Drag.type(packet) == SlotClick.PRIMARY);
        } else if (step != Drag.NONE) {
            complete = true;
        }
    }

    // MultiPlayerGameMode.handleContainerInput names every slot the click changed
    boolean contradicts(ContainerClick packet, ContainerSlots menu) {
        for (int number = 0; !stacks.isEmpty() && number < menu.size(); number++) {
            ItemStack stack = stacks.get(menu.slot(number));
            if (stack != null && !same(stack, packet.changedSlots().get(number))) {
                return true;
            }
        }
        ItemStack left = stacks.get(carried);
        return left != null && !same(left, packet.carriedItem());
    }

    void apply() {
        stacks.forEach(Slot::setByClient);
    }

    private void leaves(ItemStack left, Slot other, ItemStack moved) {
        stacks.put(click.clicked(), left);
        stacks.put(other, moved);
        complete = true;
    }

    private void divide(List<SlotClick> passed, boolean evenly) {
        ItemStack held = known(carried);
        List<SlotClick> over = new ArrayList<>(passed.size());
        for (SlotClick each : passed) {
            ItemStack stack = known(each.clicked());
            if (held == null || stack == null || !each.follows(stack) || opensBundle(held, stack, evenly)) {
                return;
            }
            if (over.size() < held.count() && each.mayDragOver(held, stack)) {
                over.add(each);
            }
        }
        complete = true;
        int left = held == null ? 0 : held.count();
        for (SlotClick each : over) {
            int count = known(each.clicked()).count();
            int share = evenly ? held.count() / over.size() : 1;
            int placed = Math.min(share, each.limit(held) - count);
            if (placed > 0) {
                stacks.put(each.clicked(), of(held, count + placed));
                left -= placed;
            }
        }
        if (!stacks.isEmpty()) {
            stacks.put(carried, of(held, left));
        }
    }

    private void swap(ItemStack stack) {
        ItemStack placed = known(click.swapped());
        boolean swaps = placed != null && !placed.equals(stack);
        if (swaps && (placed.isEmpty() || click.mayPlaceAll(placed))) {
            leaves(placed, click.swapped(), stack);
        }
    }

    private void pickUp(ItemStack stack) {
        ItemStack held = known(carried);
        boolean primary = click.button() == SlotClick.PRIMARY;
        if (held == null || !primary && click.button() != SlotClick.SECONDARY || opensBundle(held, stack, primary)) {
            return;
        }
        if (held.isEmpty()) {
            int taken = primary ? stack.count() : (stack.count() + 1) / 2;
            if (taken > 0) {
                leaves(of(stack, stack.count() - taken), carried, of(stack, taken));
            }
        } else if (!click.mayPlaceAll(held)) {
            return;
        } else if (stack.isEmpty() || stack.isSameItemSameComponents(held)) {
            int placed = Math.min(click.limit(held) - stack.count(), primary ? held.count() : 1);
            if (placed > 0) {
                leaves(of(held, stack.count() + placed), carried, of(held, held.count() - placed));
            }
        } else {
            leaves(held, carried, stack);
        }
    }

    private void quickMove(ItemStack stack) {
        if (!stack.isEmpty() && click.mayMoveToEmpty(stack)) {
            stacks.put(click.clicked(), ItemStack.EMPTY);
        }
    }

    // BundleItem.overrideStackedOnOther and overrideOtherStackedOnMe
    private static boolean opensBundle(ItemStack held, ItemStack stack, boolean primary) {
        boolean one = held.isEmpty() || stack.isEmpty();
        return (BundleClick.isBundle(held) || BundleClick.isBundle(stack)) && !(primary && one);
    }

    private static ItemStack of(ItemStack stack, int count) {
        return count == 0 ? ItemStack.EMPTY : stack.withCount(count);
    }

    private static @Nullable ItemStack known(@Nullable Slot slot) {
        ItemStack stack = slot == null || slot.predicted() ? null : slot.newest();
        if (stack == null || !slot.all(ItemStack::equals, stack)) {
            return null;
        }
        return stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    private static boolean same(ItemStack stack, @Nullable HashedStack sent) {
        if (sent == null || stack.isEmpty() || sent.isEmpty()) {
            return sent != null && stack.isEmpty() && sent.isEmpty();
        }
        return stack.type().equals(sent.type()) && stack.count() == sent.count();
    }
}
