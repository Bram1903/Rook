/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click.stack;

import ac.rook.core.player.replica.inventory.menu.OpenMenu;
import ac.rook.core.player.replica.inventory.slot.ContainerSlots;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.inventory.MenuType;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

// ResultSlot.onTake leaves what Item.getCraftingRemainder names where a stack of the grid was used up, or adds it to
// the inventory beside a larger one. The server has the same and sends neither slot
public final class CraftingRemainders {

    private static final int RESULT = 0;
    private static final int OWN_GRID = 4;
    private static final int TABLE_GRID = 9;
    private static final Map<ItemType, ItemType> REMAINDERS = Map.of(
            ItemType.MILK_BUCKET, ItemType.BUCKET,
            ItemType.WATER_BUCKET, ItemType.BUCKET,
            ItemType.LAVA_BUCKET, ItemType.BUCKET,
            ItemType.HONEY_BOTTLE, ItemType.GLASS_BOTTLE,
            ItemType.DRAGON_BREATH, ItemType.GLASS_BOTTLE);

    private CraftingRemainders() {}

    public static void include(
            ContainerClick click, ContainerSlots menu, @Nullable OpenMenu open, GameData data, List<ItemStack> moved) {
        int grid = open == null ? OWN_GRID : open.is(MenuType.CRAFTING) ? TABLE_GRID : 0;
        for (int number = 1; click.slot() == RESULT && number <= grid; number++) {
            Slot slot = menu.slot(number);
            for (int index = 0; slot != null && index < slot.possibleCount(); index++) {
                ItemType left = REMAINDERS.get(slot.possible(index).type());
                ItemStack stack = left == null ? null : data.itemStack(left, 1);
                if (stack != null && !MovedStacks.contains(moved, stack)) {
                    moved.add(stack);
                }
            }
        }
    }
}
