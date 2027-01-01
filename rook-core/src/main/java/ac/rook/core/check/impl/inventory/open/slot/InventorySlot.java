/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.slot;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.type.PacketTypes;

public final class InventorySlot implements PacketCheck<SetCarriedItem> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Slot", "Switched slot with an inventory open")
            .alertAt(3, 10)
            .banAt(15)
            .withFamily();

    @Override
    public PacketTypes<SetCarriedItem> packetTypes() {
        return PacketTypes.of(Play.Serverbound.SET_CARRIED_ITEM);
    }

    @Override
    public void packet(RookPlayer player, SetCarriedItem selection) {
        Inventory inventory = player.inventory();
        if (inventory.menus().stayedOpen() && inventory.selectedSlot().changed()) {
            flagAndMitigate(
                    player, MitigationLadder.INVENTORY, MitigationLadder.SLOT, "hotbar slot " + (selection.slot() + 1));
        }
    }
}
