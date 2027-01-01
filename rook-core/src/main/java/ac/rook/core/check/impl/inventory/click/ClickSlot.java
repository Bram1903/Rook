/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.click;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.inventory.click.ClickTarget;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.type.PacketTypes;

public final class ClickSlot implements PacketCheck<ContainerClick> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Click", "Slot", "Clicked a slot that does not exist")
            .alertAt(3, 10)
            .banAt(10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<ContainerClick> packetTypes() {
        return PacketTypes.of(Play.Serverbound.CONTAINER_CLICK);
    }

    @Override
    public void packet(RookPlayer player, ContainerClick click) {
        if (player.mayBeCreative()) {
            return;
        }
        if (outsideInventory(player.inventory(), click)) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, "slot " + click.slot());
        }
    }

    private static boolean outsideInventory(Inventory inventory, ContainerClick click) {
        return switch (ClickTarget.of(click.slot())) {
            case SLOT -> inventory.hasSlot(click.containerId(), click.slot()).isFalse();
            case IMPOSSIBLE -> true;
            case OUTSIDE_SCREEN, EMPTY_SPACE -> false;
        };
    }
}
