/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click;

import ac.rook.core.player.replica.inventory.menu.OpenMenu;
import ac.rook.core.player.replica.inventory.slot.ContainerSlots;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.equipment.Equippable;
import org.jspecify.annotations.Nullable;

import java.util.List;

// AbstractContainerMenu.doClick: what a click can leave in a slot of the player and on the cursor
final class SlotClick {

    static final int PRIMARY = 0; // AbstractContainerMenu.getClickAction
    static final int SECONDARY = 1;
    private static final int DEFAULT_MAX_STACK = 64; // Item.DEFAULT_MAX_STACK_SIZE
    private static final int RESULT = 0; // InventoryMenu.RESULT_SLOT
    private static final int ARMOR = 5; // InventoryMenu.ARMOR_SLOT_START
    private static final int INVENTORY = 9; // InventoryMenu.INV_SLOT_START
    private static final int HOTBAR = 36; // InventoryMenu.USE_ROW_SLOT_START
    private static final int OFF_HAND = 45; // InventoryMenu.SHIELD_SLOT

    private static final List<EquipmentSlot> ARMOR_SLOTS =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private final InventoryMenu inventory;
    private final ContainerSlots menu;
    private final boolean mayBeCreative;
    private final @Nullable ContainerInput input;
    private final int button;
    private final int number;
    private final @Nullable Slot clicked;
    private final @Nullable Slot swapped;

    SlotClick(InventoryMenu inventory, ContainerSlots menu, ContainerClick click, boolean mayBeCreative) {
        this.inventory = inventory;
        this.menu = menu;
        this.mayBeCreative = mayBeCreative;
        boolean dragged = endsOnOneSlot(click);
        this.input = dragged ? ContainerInput.PICKUP : click.containerInput();
        this.button = dragged ? click.button() >> ScreenClick.QUICK_CRAFT_TYPE_SHIFT : click.button();
        this.number = dragged ? click.changedSlots().keySet().iterator().next() : click.slot();
        this.clicked = menu.slot(number);
        this.swapped = ContainerInput.SWAP.equals(input) ? swapped(button) : null;
    }

    // AbstractContainerMenu.doClick ends a drag over one slot as a click on it
    private static boolean endsOnOneSlot(ContainerClick click) {
        return Drag.step(click) == ScreenClick.QUICK_CRAFT_END
                && click.changedSlots().size() == 1;
    }

    private @Nullable Slot swapped(int button) {
        if (button == InventoryIndex.OFF_HAND) {
            return inventory.offHand();
        }
        return InventoryIndex.isHotbarSlot(button) ? inventory.hotbar(button) : null;
    }

    @Nullable
    Slot swapped() {
        return swapped;
    }

    ContainerSlots menu() {
        return menu;
    }

    @Nullable
    Slot clicked() {
        return clicked;
    }

    int number() {
        return number;
    }

    int button() {
        return button;
    }

    boolean isPickup() {
        return ContainerInput.PICKUP.equals(input);
    }

    // whether doClick does with the stack clicked what it does for any slot of the player. ArmorSlot.mayPickup holds a
    // bound stack
    boolean follows(ItemStack stack) {
        boolean bound = hasLowerLimit() && InventoryMenu.isBound(stack);
        return !mayBeCreative && !bound && ofPlayer(number);
    }

    // AbstractContainerMenu.canItemQuickReplace and Slot.mayPlace
    boolean mayDragOver(ItemStack held, ItemStack stack) {
        boolean fits = stack.isEmpty() || stack.isSameItemSameComponents(held) && stack.count() <= maxStackSize(stack);
        return fits && mayPlace(held);
    }

    boolean isQuickMoveOfInventory() {
        return ContainerInput.QUICK_MOVE.equals(input) && menu == inventory;
    }

    boolean mayPlaceAll(ItemStack stack) {
        return stack.count() <= limit(stack) && !isForOthers(stack) && mayPlace(stack);
    }

    int limit(ItemStack stack) {
        return hasLowerLimit() ? 1 : maxStackSize(stack);
    }

    // InventoryMenu.quickMoveStack takes the whole stack to an empty slot, whatever the others hold
    boolean mayMoveToEmpty(ItemStack stack) {
        for (int each = INVENTORY; each < OFF_HAND && !isForOthers(stack); each++) {
            Slot slot = menu.slot(each);
            if (slot != null && mayMoveTo(each, stack) && slot.isEmpty().isTrue()) {
                return true;
            }
        }
        return false;
    }

    // Equippable.canBeEquippedBy
    private static boolean isForOthers(ItemStack stack) {
        Equippable equippable = stack.get(DataComponentType.EQUIPPABLE);
        return equippable != null && equippable.allowedEntities() != null;
    }

    boolean mayBecome(int number, Slot slot, HashedStack sent) {
        if (mayBeCreative || slot.mayHoldOther() || !ofPlayer(number)) {
            return true;
        }
        for (int index = 0; index < slot.possibleCount(); index++) {
            if (mayBecome(slot, slot.possible(index), sent)) {
                return true;
            }
        }
        return false;
    }

    private boolean ofPlayer(int number) {
        return menu instanceof OpenMenu open ? !open.isContainerSlot(number) : number >= ARMOR;
    }

    private boolean mayBecome(Slot slot, ItemStack from, HashedStack sent) {
        int min = from.count() - slot.maxTaken();
        boolean filledOrUntouched = min <= 0 || is(from, sent) && sent.count() >= min;
        if (filledOrUntouched) {
            return true;
        }
        if (slot == swapped) {
            return clicked != null && mayPlace(from) && (mayHold(clicked, sent) || hasLowerLimit() && is(from, sent));
        }
        if (ContainerInput.PICKUP_ALL.equals(input)) {
            return mayCollect(from, sent, min);
        }
        return slot == clicked && clickedMayBecome(from, sent, min);
    }

    private boolean clickedMayBecome(ItemStack from, HashedStack sent, int min) {
        return switch (input) {
            case PICKUP -> mayPickUp(from, sent, min);
            case THROW ->
                menu.carried().isEmpty().canBeTrue()
                        && isRemainder(from, sent, button == PRIMARY ? min - 1 : 0, from.count() - 1);
            case SWAP -> swapped != null && mayHold(swapped, sent);
            case QUICK_MOVE -> isRemainder(from, sent, min - room(from), from.count());
            case null, default -> false;
        };
    }

    private boolean mayPickUp(ItemStack from, HashedStack sent, int min) {
        Slot carried = menu.carried();
        if (button != PRIMARY && button != SECONDARY) {
            return false;
        }
        if (BundleClick.isBundle(from) && staysInSlot(carried)) {
            return false;
        }
        if (button == PRIMARY && BundleClick.mayBeBundle(carried)) {
            if (isRemainder(from, sent, min - BundleClick.room(carried, from), from.count())) {
                return true;
            }
            if (BundleClick.certainlyBundle(carried)) {
                return false;
            }
        }
        return carried.isEmpty().canBeTrue() && isPickupRemainder(from, sent, min)
                || !sent.isEmpty() && mayHold(carried, sent);
    }

    // AbstractContainerMenu.doClick takes the whole stack, or the larger half of it with the other button
    private boolean isPickupRemainder(ItemStack from, HashedStack sent, int min) {
        return button == PRIMARY ? isRemainder(from, sent, 0, 0) : isRemainder(from, sent, min / 2, from.count() / 2);
    }

    // a bundle takes what is on the cursor, or gives an item to an empty one
    private boolean staysInSlot(Slot carried) {
        TriState empty = carried.isEmpty();
        return button == PRIMARY ? empty.isFalse() && !BundleClick.mayBeBundle(carried) : empty.isTrue();
    }

    private boolean mayCollect(ItemStack from, HashedStack sent, int min) {
        Slot carried = menu.carried();
        for (int index = 0; index < carried.possibleCount(); index++) {
            ItemStack stack = carried.possible(index);
            if (!stack.isEmpty() && stack.type().equals(from.type())) {
                int taken = maxStackSize(stack) - stack.count() + carried.maxTaken();
                return isRemainder(from, sent, min - taken, from.count());
            }
        }
        return carried.mayHoldOther();
    }

    // Player.quickMoveStack of the player's own menu fills its other slots, and of another menu that menu's too
    private int room(ItemStack stack) {
        int room = 0;
        boolean ownMenu = menu == inventory;
        for (int each = ownMenu ? ARMOR : 0; each < menu.size(); each++) {
            Slot slot = menu.slot(each);
            boolean reached = slot != null && slot != clicked && (ownMenu ? mayMoveTo(each, stack) : reaches(each));
            if (reached) {
                room += room(slot, stack);
            }
        }
        return room;
    }

    private boolean mayMoveTo(int each, ItemStack stack) {
        if (each < INVENTORY || each >= OFF_HAND) {
            return isEquippableIn(each, stack);
        }
        boolean toHotbar = each >= HOTBAR;
        return number < INVENTORY || number >= OFF_HAND || toHotbar != number >= HOTBAR;
    }

    // quickMoveStack of another menu never fills the rows the stack is in, and of a storage the storage alone
    private boolean reaches(int each) {
        if (!(menu instanceof OpenMenu open) || open.isContainerSlot(each)) {
            return true;
        }
        int hotbar = menu.size() - InventoryIndex.HOTBAR_SIZE;
        return !open.storage() && each >= hotbar != number >= hotbar;
    }

    private static int room(Slot slot, ItemStack stack) {
        int room = slot.mayHoldOther() ? stack.count() : 0;
        for (int index = 0; index < slot.possibleCount(); index++) {
            ItemStack held = slot.possible(index);
            int min = held.count() - slot.maxTaken();
            if (min <= 0) {
                return stack.count();
            }
            if (held.type().equals(stack.type())) {
                room = Math.max(room, maxStackSize(held) - min);
            }
        }
        return room;
    }

    boolean mayCarry(HashedStack sent) {
        Slot carried = menu.carried();
        if (mayBeCreative || mayHold(carried, sent) || clicked != null && !ofPlayer(number)) {
            return true;
        }
        return switch (input) {
            case PICKUP ->
                sent.isEmpty()
                        || clicked != null && (BundleClick.mayTakeOut(clicked, sent) || holds(clicked, sent))
                        || holds(carried, sent);
            case QUICK_CRAFT -> sent.isEmpty() || holds(carried, sent);
            case PICKUP_ALL -> holds(carried, sent);
            case null, default -> false;
        };
    }

    // Slot.mayPlace of the slot clicked in the player's own menu. One of another menu may take any item
    private boolean mayPlace(ItemStack stack) {
        if (menu != inventory || number > RESULT && number < ARMOR || number >= INVENTORY) {
            return true;
        }
        return number != RESULT && isEquippableIn(number, stack);
    }

    // LivingEntity.isEquippableInSlot of the four slots for armor and the off hand, from the head down
    private static boolean isEquippableIn(int number, ItemStack stack) {
        Equippable equippable = stack.get(DataComponentType.EQUIPPABLE);
        EquipmentSlot slot = number == OFF_HAND ? EquipmentSlot.OFFHAND : ARMOR_SLOTS.get(number - ARMOR);
        return equippable != null && equippable.slot().equals(slot);
    }

    // Slot.getMaxStackSize, one in an armor slot and in some of another menu, which leaves the rest of a stack
    private boolean hasLowerLimit() {
        return !ofPlayer(number) || number < INVENTORY && menu == inventory;
    }

    private static boolean mayHold(Slot slot, HashedStack sent) {
        if (slot.mayHoldOther()) {
            return true;
        }
        for (int index = 0; index < slot.possibleCount(); index++) {
            ItemStack stack = slot.possible(index);
            if (isRemainder(stack, sent, stack.count() - slot.maxTaken(), stack.count())) {
                return true;
            }
        }
        return false;
    }

    private static boolean holds(Slot slot, HashedStack sent) {
        return slot.mayHoldOther() || slot.any((of, stack) -> is(stack, of), sent);
    }

    private static boolean isRemainder(ItemStack stack, HashedStack sent, int min, int max) {
        return sent.isEmpty() ? min <= 0 : is(stack, sent) && sent.count() >= min && sent.count() <= max;
    }

    private static boolean is(ItemStack stack, HashedStack sent) {
        return !sent.isEmpty() && stack.type().equals(sent.type());
    }

    static int maxStackSize(ItemStack stack) {
        Integer max = stack.get(DataComponentType.MAX_STACK_SIZE);
        return max == null ? DEFAULT_MAX_STACK : max;
    }
}
