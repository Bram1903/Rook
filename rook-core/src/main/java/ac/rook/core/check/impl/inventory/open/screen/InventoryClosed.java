/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.screen;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.ContainerButtonClick;
import ac.rook.protocol.packet.type.PacketTypes;

public final class InventoryClosed implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Closed", "Clicked a closed inventory")
            .alertAt(3, 10)
            .banAt(15)
            .withFamily();

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.CONTAINER_BUTTON_CLICK, Play.Serverbound.CONTAINER_CLICK);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        switch (packet) {
            case ContainerClick click -> checkOpen(player, click.containerId());
            case ContainerButtonClick click -> checkOpen(player, click.containerId());
            default -> {}
        }
    }

    private void checkOpen(RookPlayer player, int containerId) {
        if (!player.inventory().menus().mayHaveOpen(containerId)) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, "inventory id " + containerId);
        } else if (containerId == InventoryMenu.CONTAINER_ID
                && player.inventoryReports().open().isFalse()) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, "Lunar Client did not report an open inventory");
        }
    }
}
