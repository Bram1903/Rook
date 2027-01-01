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
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;

public final class InventoryPick implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Pick", "Picked a block with an inventory open")
            .alertAt(3, 10)
            .banAt(15)
            .withFamily();

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PICK_ITEM_FROM_BLOCK, Play.Serverbound.PICK_ITEM_FROM_ENTITY);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (player.inventory().menus().open().isTrue()) {
            flagAndMitigate(player, MitigationLadder.INVENTORY);
        }
    }
}
