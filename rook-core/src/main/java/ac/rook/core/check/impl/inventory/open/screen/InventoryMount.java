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
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.input.HeldKeys;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.type.PacketTypes;

// Minecraft.handleKeybinds opens the mount's inventory instead of the player's own, which may only be open from before
public final class InventoryMount implements PacketCheck<ContainerClick>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Mount", "Clicked the wrong inventory while riding")
            .alertAt(3, 10)
            .banAt(15)
            .withFamily();

    private boolean screenClosed;

    @Override
    public PacketTypes<ContainerClick> packetTypes() {
        return PacketTypes.of(Play.Serverbound.CONTAINER_CLICK);
    }

    @Override
    public void packet(RookPlayer player, ContainerClick click) {
        if (player.inventory().menus().certainlyOwn(click.containerId())
                && screenClosed
                && player.vehicle().opensInventory().isTrue()) {
            flagAndMitigate(player, MitigationLadder.INVENTORY);
        }
    }

    @Override
    public void tickEnd(RookPlayer player) {
        screenClosed = player.vehicle().opensInventory().isTrue() && (screenClosed || moves(player));
    }

    private static boolean moves(RookPlayer player) {
        return player.keys().movementKeyDown() && HeldKeys.certain(player);
    }
}
