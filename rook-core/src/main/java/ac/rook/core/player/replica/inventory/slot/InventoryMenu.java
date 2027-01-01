/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.slot;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.inventory.MenuLayout;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.enchantment.ItemEnchantments;
import ac.rook.protocol.world.item.enchantment.Enchantment;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

public final class InventoryMenu implements ContainerSlots {

    public static final int CONTAINER_ID = 0;

    private final MenuLayout layout;
    private final Slot[] slots;
    private final Slot[] hotbar = new Slot[InventoryIndex.HOTBAR_SIZE];

    @Getter
    private final Slot offHand;

    @Getter
    private final Slot carried;

    @Getter
    private final Slot body;

    @Getter
    private final Slot saddle;

    @Getter
    private final MenuStateId stateId;

    public InventoryMenu(Transactions transactions, GameData data) {
        this.layout = data.inventoryMenuLayout();
        this.slots = create(layout.size(), transactions);
        this.offHand = slots[layout.menuSlot(InventoryIndex.OFF_HAND)];
        this.carried = new Slot(transactions);
        this.body = new Slot(transactions);
        this.saddle = new Slot(transactions);
        this.stateId = new MenuStateId(transactions);

        for (int selected = 0; selected < InventoryIndex.HOTBAR_SIZE; selected++) {
            hotbar[selected] = slots[layout.menuSlot(selected)];
        }
    }

    @Override
    public int size() {
        return slots.length;
    }

    @Override
    public @Nullable Slot slot(int number) {
        return number >= 0 && number < slots.length ? slots[number] : null;
    }

    public @Nullable Slot inventorySlot(int inventoryIndex) {
        return switch (inventoryIndex) {
            case InventoryIndex.BODY -> body;
            case InventoryIndex.SADDLE -> saddle;
            default -> slot(layout.menuSlot(inventoryIndex));
        };
    }

    public @Nullable Slot equipment(EquipmentSlot equipment) {
        if (EquipmentSlot.FEET.equals(equipment)) {
            return inventorySlot(InventoryIndex.FEET);
        }
        if (EquipmentSlot.LEGS.equals(equipment)) {
            return inventorySlot(InventoryIndex.LEGS);
        }
        if (EquipmentSlot.CHEST.equals(equipment)) {
            return inventorySlot(InventoryIndex.CHEST);
        }
        if (EquipmentSlot.HEAD.equals(equipment)) {
            return inventorySlot(InventoryIndex.HEAD);
        }
        if (EquipmentSlot.OFFHAND.equals(equipment)) {
            return offHand;
        }
        if (EquipmentSlot.BODY.equals(equipment)) {
            return body;
        }
        return EquipmentSlot.SADDLE.equals(equipment) ? saddle : null;
    }

    public Slot hotbar(int selected) {
        return hotbar[selected];
    }

    // EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE, which holds for all but a creative player
    public static boolean isBound(ItemStack worn) {
        ItemEnchantments enchantments = worn.get(DataComponentType.ENCHANTMENTS);
        return enchantments != null && enchantments.levels().containsKey(Enchantment.BINDING_CURSE);
    }

    private static Slot[] create(int size, Transactions transactions) {
        Slot[] slots = new Slot[size];
        for (int number = 0; number < slots.length; number++) {
            slots[number] = new Slot(transactions);
        }
        return slots;
    }
}
