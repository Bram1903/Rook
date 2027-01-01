/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click;

import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.world.inventory.ContainerInput;

// Essential, a mod, releases the mouse on an inventory that is long closed, where vanilla clicks on an open one first
public final class ClosedInventoryClick {

    private ClosedInventoryClick() {}

    public static boolean is(ContainerClick click, Inventory inventory) {
        return click.containerId() == InventoryMenu.CONTAINER_ID
                && movesNothing(click)
                && ScreenClick.sendable(click).isTrue()
                && slotExists(click, inventory)
                && !inventory.menus().seenOpen();
    }

    private static boolean movesNothing(ContainerClick click) {
        ContainerInput input = click.containerInput();
        return (ContainerInput.PICKUP_ALL.equals(input) || ContainerInput.QUICK_CRAFT.equals(input))
                && click.carriedItem().isEmpty()
                && click.changedSlots().isEmpty();
    }

    private static boolean slotExists(ContainerClick click, Inventory inventory) {
        return ClickTarget.of(click.slot()) != ClickTarget.SLOT
                || inventory.hasSlot(click.containerId(), click.slot()).isTrue();
    }
}
