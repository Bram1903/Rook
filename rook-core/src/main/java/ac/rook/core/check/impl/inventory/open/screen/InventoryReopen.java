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
import ac.rook.protocol.packet.play.serverbound.inventory.ServerboundContainerClose;
import ac.rook.protocol.packet.play.serverbound.player.state.ClientTickEnd;
import ac.rook.protocol.packet.type.PacketTypes;

// Minecraft.handleKeybinds opens the player's own inventory once a tick, behind the clicks of the tick
public final class InventoryReopen implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Reopen", "Clicked an inventory closed in the same tick")
            .alertAt(3, 10)
            .banAt(15)
            .withFamily();

    private int closes;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(
                Play.Serverbound.CLIENT_TICK_END, Play.Serverbound.CONTAINER_CLICK, Play.Serverbound.CONTAINER_CLOSE);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        switch (packet) {
            case ServerboundContainerClose _ -> closes++;
            case ClientTickEnd _ -> closes = 0;
            case ContainerClick click
            when click.containerId() == InventoryMenu.CONTAINER_ID && closes > 0 ->
                flagAndMitigate(player, MitigationLadder.INVENTORY);
            default -> {}
        }
    }
}
