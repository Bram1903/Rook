/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.player.inventory;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetContent;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetSlot;
import ac.rook.protocol.packet.play.clientbound.inventory.SetCursorItem;
import ac.rook.protocol.packet.play.clientbound.inventory.SetHeldSlot;
import ac.rook.protocol.packet.play.clientbound.inventory.SetPlayerInventory;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCreativeModeSlot;

public final class RecordedInventoryTracker {

    private final RecordedInventory inventory;

    public RecordedInventoryTracker(RecordedInventory inventory) {
        this.inventory = inventory;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Play.Clientbound.CONTAINER_SET_CONTENT, this::containerSetContent);
        listeners.listen(Play.Clientbound.CONTAINER_SET_SLOT, this::containerSetSlot);
        listeners.listen(Play.Clientbound.SET_CURSOR_ITEM, this::setCursorItem);
        listeners.listen(Play.Clientbound.SET_PLAYER_INVENTORY, this::setPlayerInventory);
        listeners.listen(Play.Clientbound.SET_HELD_SLOT, this::setHeldSlot);
        listeners.listen(Play.Serverbound.SET_CARRIED_ITEM, this::setCarriedItem);
        listeners.listen(Play.Serverbound.SET_CREATIVE_MODE_SLOT, this::setCreativeModeSlot);
        listeners.listen(Play.Serverbound.PLAYER_ACTION, this::playerAction);
    }

    private void containerSetContent(ContainerSetContent packet, PacketPlace place) {
        inventory.content(packet.containerId(), packet.items());
        inventory.carried(RecordedItem.whole(packet.carriedItem()));
    }

    private void containerSetSlot(ContainerSetSlot packet, PacketPlace place) {
        inventory.menuSlot(packet.containerId(), packet.slot(), RecordedItem.whole(packet.item()));
    }

    private void setCursorItem(SetCursorItem packet, PacketPlace place) {
        inventory.carried(RecordedItem.whole(packet.item()));
    }

    private void setPlayerInventory(SetPlayerInventory packet, PacketPlace place) {
        inventory.inventorySlot(packet.slot(), RecordedItem.whole(packet.item()));
    }

    private void setHeldSlot(SetHeldSlot packet, PacketPlace place) {
        inventory.select(packet.slot());
    }

    private void setCarriedItem(SetCarriedItem packet, PacketPlace place) {
        inventory.select(packet.slot());
    }

    // a slot below 0 is a drop
    private void setCreativeModeSlot(SetCreativeModeSlot packet, PacketPlace place) {
        inventory.slot(packet.slot(), RecordedItem.whole(packet.item()));
    }

    private void playerAction(PlayerAction packet, PacketPlace place) {
        if (PlayerAction.Action.DROP_ALL_ITEMS.equals(packet.action())) {
            inventory.dropAll();
        } else if (PlayerAction.Action.DROP_ITEM.equals(packet.action())) {
            inventory.dropOne();
        }
    }
}
