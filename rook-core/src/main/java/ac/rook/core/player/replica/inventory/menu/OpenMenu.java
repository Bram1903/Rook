/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.menu;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.inventory.slot.ContainerSlots;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.MenuStateId;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.protocol.world.inventory.MenuLayout;
import ac.rook.protocol.world.inventory.MenuType;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.trading.MerchantOffer;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class OpenMenu implements ContainerSlots {

    // AbstractContainerMenu.addStandardInventorySlots: the inventory's 27 slots from index 9, then the hotbar's 9
    private static final int INVENTORY = 27;
    private static final int STANDARD = INVENTORY + InventoryIndex.HOTBAR_SIZE;

    // ChestMenu.quickMoveStack and the menus like it move a stack of the player into their own slots alone
    private static final Set<MenuType> STORAGE = Set.of(
            MenuType.GENERIC_9X1,
            MenuType.GENERIC_9X2,
            MenuType.GENERIC_9X3,
            MenuType.GENERIC_9X4,
            MenuType.GENERIC_9X5,
            MenuType.GENERIC_9X6,
            MenuType.GENERIC_3X3,
            MenuType.HOPPER,
            MenuType.SHULKER_BOX,
            MenuType.CRAFTER_3X3);

    private final Transactions transactions;
    private final InventoryMenu inventory;

    @Getter
    private final int containerId;

    @Getter
    private final long sentNanos; // when the server opened it

    private final @Nullable MenuType type;
    private final @Nullable MenuLayout layout;

    @Getter
    private final Slot carried;

    @Getter
    private final MenuStateId stateId;

    private final Set<ItemType> costs = new HashSet<>(0);

    private boolean closedByClient;

    private @Nullable Slot[] own;

    OpenMenu(
            Transactions transactions,
            InventoryMenu inventory,
            int containerId,
            long sentNanos,
            @Nullable MenuType type,
            @Nullable MenuLayout layout) {
        this.transactions = transactions;
        this.inventory = inventory;
        this.containerId = containerId;
        this.sentNanos = sentNanos;
        this.type = type;
        this.layout = layout;
        this.carried = new Slot(transactions);
        this.stateId = new MenuStateId(transactions);
        this.own = layout == null ? null : ownSlots(layout, transactions);
    }

    public boolean is(MenuType menuType) {
        return menuType.equals(type);
    }

    public boolean storage() {
        return type != null && STORAGE.contains(type);
    }

    void offers(List<MerchantOffer> offers) {
        for (MerchantOffer offer : offers) {
            costs.add(offer.costA().item());
            if (offer.costB() != null) {
                costs.add(offer.costB().item());
            }
        }
    }

    // MerchantMenu.tryMoveItems takes the cost items of an offer out of the player's slots, and puts what the payment
    // slots had into a slot that has it or is empty
    public boolean trades(Slot slot) {
        boolean paid = !payment(0).isEmpty().isTrue() || !payment(1).isEmpty().isTrue();
        for (int index = 0; index < slot.possibleCount(); index++) {
            ItemStack stack = slot.possible(index);
            if (stack.isEmpty() ? paid : costs.contains(stack.type()) || pays(0, stack) || pays(1, stack)) {
                return true;
            }
        }
        return slot.mayHoldOther();
    }

    private Slot payment(int number) {
        return Objects.requireNonNull(slot(number));
    }

    private boolean pays(int number, ItemStack with) {
        Slot payment = payment(number);
        for (int index = 0; index < payment.possibleCount(); index++) {
            if (payment.possible(index).type().equals(with.type())) {
                return true;
            }
        }
        return false;
    }

    // a write for a menu the client closed changes nothing, not even the player's own slots in it
    void set(int number, ItemStack stack) {
        Slot slot = slot(number);
        if (slot != null) {
            slot.setIf(() -> !closedByClient, stack);
            stateId.written(number, slot);
        }
    }

    void closedByClient() {
        closedByClient = true;
    }

    public boolean ofMount() {
        return layout == null;
    }

    @Override
    public int size() {
        return own == null ? 0 : own.length;
    }

    @Override
    public @Nullable Slot slot(int number) {
        if (own == null || number < 0 || number >= own.length) {
            return null;
        }
        Slot slot = own[number];
        return slot != null ? slot : inventory.inventorySlot(inventoryIndex(number));
    }

    public boolean isContainerSlot(int number) {
        return own != null && number >= 0 && number < own.length && own[number] != null;
    }

    // HorseInventoryMenu and NautilusInventoryMenu add their own slots and then the standard ones, and the server sends
    // every slot in the first content: so a mount's own slots are all but the last 36
    void createSlots(int size) {
        if (own != null || size < STANDARD) {
            return;
        }
        own = new Slot[size];
        for (int number = 0; number < size - STANDARD; number++) {
            own[number] = new Slot(transactions);
        }
    }

    private int inventoryIndex(int number) {
        if (layout != null) {
            return layout.inventoryIndex(number);
        }
        int standard = number - (size() - STANDARD);
        return standard < INVENTORY ? InventoryIndex.HOTBAR_SIZE + standard : standard - INVENTORY;
    }

    private static @Nullable Slot[] ownSlots(MenuLayout layout, Transactions transactions) {
        @Nullable Slot[] own = new Slot[layout.size()];
        for (int number = 0; number < own.length; number++) {
            if (layout.inventoryIndex(number) < 0) {
                own[number] = new Slot(transactions);
            }
        }
        return own;
    }
}
