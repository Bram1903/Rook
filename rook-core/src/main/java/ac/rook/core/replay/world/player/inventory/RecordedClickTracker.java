/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.player.inventory;

import ac.rook.core.player.replica.inventory.click.stack.HashedComponents;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.core.replay.world.session.RecordedSession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;

import java.util.List;

public final class RecordedClickTracker {

    private final RecordedInventory inventory;
    private final RecordedSession session;

    public RecordedClickTracker(RecordedInventory inventory, RecordedSession session) {
        this.inventory = inventory;
        this.session = session;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Play.Serverbound.CONTAINER_CLICK, this::containerClick);
    }

    private void containerClick(ContainerClick packet, PacketPlace place) {
        if (!inventory.hasMenu(packet.containerId())) {
            return;
        }
        List<RecordedItem> before = inventory.all();
        if (swapsOffHand(packet)) {
            inventory.inventorySlot(InventoryIndex.OFF_HAND, inventory.containerSlot(packet.slot()));
        }
        packet.changedSlots()
                .forEach((number, stack) -> inventory.menuSlot(packet.containerId(), number, find(stack, before)));
        inventory.carried(find(packet.carriedItem(), before));
    }

    // AbstractContainerMenu.doClick, where a container's menu does not have the off hand as a slot
    private static boolean swapsOffHand(ContainerClick packet) {
        return packet.containerId() != InventoryMenu.CONTAINER_ID
                && ContainerInput.SWAP.equals(packet.containerInput())
                && packet.button() == InventoryIndex.OFF_HAND
                && packet.changedSlots().containsKey(packet.slot());
    }

    private RecordedItem find(HashedStack described, List<RecordedItem> before) {
        if (described.isEmpty()) {
            return RecordedItem.NONE;
        }
        ItemStack whole = described.stack();
        if (whole != null) {
            return RecordedItem.whole(whole);
        }
        for (RecordedItem item : before) {
            ItemStack stack = item.stack();
            if (stack.type().equals(described.type()) && HashedComponents.same(stack, described)) {
                return RecordedItem.whole(stack.withCount(described.count()));
            }
        }
        ItemStack plain = session.data().itemStack(described.type(), described.count());
        if (plain == null) {
            return RecordedItem.UNKNOWN;
        }
        return new RecordedItem(plain, HashedComponents.same(plain, described));
    }
}
