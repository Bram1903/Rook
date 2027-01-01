/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click;

import ac.rook.core.player.replica.inventory.click.stack.MovedStacks;
import ac.rook.core.player.replica.inventory.slot.ContainerSlots;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.container.BundleContents;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

// BundleItem.overrideStackedOnOther and overrideOtherStackedOnMe: a bundle and the item it gave, as a click leaves them
final class BundleTransfer {

    private static final int NOT_FOUND = -1;
    private static final int MAX_ITEMS = 99; // Item.ABSOLUTE_MAX_STACK_SIZE, by BundleContents.getWeight
    private static final int MAX_SHOWN = 12; // BundleContents.getNumberOfItemsToShow, of which the client selects one
    private static final int MAX_POSSIBLE = 8;

    @Getter
    private final List<ItemStack> stacks = new ArrayList<>(0);

    @Getter
    private boolean complete = true;

    private BundleTransfer() {}

    static BundleTransfer of(SlotClick click, ContainerClick packet, ContainerSlots menu) {
        BundleTransfer transfer = new BundleTransfer();
        Slot clicked = click.clicked();
        HashedStack left = packet.changedSlots().get(click.number());
        if (click.isPickup() && clicked != null) {
            transfer.include(click.button(), clicked, menu.carried(), packet.carriedItem());
            if (left != null) {
                transfer.include(click.button(), menu.carried(), clicked, left);
            }
        }
        return transfer;
    }

    private void include(int button, Slot bundles, Slot others, HashedStack left) {
        for (ItemStack bundle : possible(bundles)) {
            BundleContents contents = bundle.get(DataComponentType.BUNDLE_CONTENTS);
            if (contents == null || contents.items().size() > MAX_ITEMS) {
                continue;
            }
            if (button == SlotClick.SECONDARY && others.isEmpty().canBeTrue()) {
                removeOne(bundle, contents.items(), left);
            } else if (button == SlotClick.PRIMARY) {
                insert(bundle, contents, others, left);
            }
        }
        if (!complete && button == SlotClick.SECONDARY && others.isEmpty().canBeTrue()) {
            taken(bundles, left);
        }
    }

    // the item taken out is known even where the bundle it came from is one of too many
    private void taken(Slot bundles, HashedStack left) {
        for (int index = 0; index < bundles.possibleCount() && stacks.size() <= MovedStacks.MAX_DIFFERENT; index++) {
            BundleContents contents = bundles.possible(index).get(DataComponentType.BUNDLE_CONTENTS);
            List<ItemStack> items = contents == null ? List.of() : contents.items();
            for (int shown = 0; shown < Math.min(items.size(), MAX_SHOWN); shown++) {
                if (items.get(shown).type().equals(left.type())) {
                    add(items.get(shown));
                }
            }
        }
    }

    private void removeOne(ItemStack bundle, List<ItemStack> items, HashedStack left) {
        for (int index = 0; index < Math.min(items.size(), MAX_SHOWN); index++) {
            ItemStack item = items.get(index);
            if (item.type().equals(left.type())) {
                add(item);
                add(with(bundle, without(items, index)));
            }
        }
    }

    private void insert(ItemStack bundle, BundleContents contents, Slot others, HashedStack left) {
        for (ItemStack other : possible(others)) {
            int inserted = other.count() - left.count();
            if (!other.isEmpty() && inserted > 0 && inserted <= BundleClick.room(contents, other)) {
                add(with(bundle, inserted(contents.items(), other.withCount(inserted))));
            }
        }
    }

    private void add(ItemStack stack) {
        if (!MovedStacks.contains(stacks, stack)) {
            stacks.add(stack);
        }
    }

    // the newest first, as the server sends a slot again where a click was on an older stack
    private List<ItemStack> possible(Slot slot) {
        List<ItemStack> possible = new ArrayList<>(1);
        for (int index = slot.possibleCount() - 1; index >= 0; index--) {
            ItemStack stack = slot.possible(index);
            if (possible.contains(stack)) {
                continue;
            }
            if (possible.size() == MAX_POSSIBLE) {
                complete = false;
                break;
            }
            possible.add(stack);
        }
        return possible;
    }

    // BundleContents.Mutable.tryInsert puts an item in front, together with the same one the bundle has
    private static List<ItemStack> inserted(List<ItemStack> items, ItemStack item) {
        int same = SlotClick.maxStackSize(item) > 1 ? indexOfSame(items, item) : NOT_FOUND;
        List<ItemStack> after = same == NOT_FOUND ? new ArrayList<>(items) : without(items, same);
        int merged = same == NOT_FOUND ? 0 : items.get(same).count();
        after.addFirst(item.withCount(item.count() + merged));
        return after;
    }

    private static int indexOfSame(List<ItemStack> items, ItemStack item) {
        for (int index = 0; index < items.size(); index++) {
            if (items.get(index).isSameItemSameComponents(item)) {
                return index;
            }
        }
        return NOT_FOUND;
    }

    private static List<ItemStack> without(List<ItemStack> items, int index) {
        List<ItemStack> rest = new ArrayList<>(items);
        rest.remove(index);
        return rest;
    }

    private static ItemStack with(ItemStack bundle, List<ItemStack> items) {
        return bundle.with(DataComponentType.BUNDLE_CONTENTS, new BundleContents(items));
    }
}
