/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.movement;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.level.PortalContact;
import ac.rook.core.player.replica.movement.input.HeldKeys;
import ac.rook.core.player.replica.movement.input.Keys;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.ServerboundContainerClose;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.input.Input;
import org.jspecify.annotations.Nullable;

public final class InventoryMove implements PacketCheck<ServerboundPacket>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Move", "Moved with an inventory open")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    private @Nullable Input flaggedKeys;
    private int level;
    private boolean keysCertain;
    private boolean closedMoving;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.CONTAINER_CLICK, Play.Serverbound.CONTAINER_CLOSE);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        switch (packet) {
            case ServerboundContainerClose close -> closedMoving = closedMoving(player, close);
            case ContainerClick click when player.inventory().menus().wasOpen(click.containerId()) -> checkOpen(player);
            default -> {}
        }
    }

    // a screen the server opens comes up between two ticks, and may close again before the client sends its keys
    private boolean closedMoving(RookPlayer player, ServerboundContainerClose close) {
        return close.containerId() == InventoryMenu.CONTAINER_ID
                && keysCertain
                && player.keys().movementKeyDown()
                && !closedByPortal(player);
    }

    private void checkOpen(RookPlayer player) {
        Keys keys = player.keys();
        if (!keysCertain || !player.inventory().menus().open().isTrue() || !keys.movementKeyDown()) {
            flaggedKeys = null;
            return;
        }
        if (!keys.down().equals(flaggedKeys)) {
            flaggedKeys = keys.down();
            level = flag(player, keys.movementKeys());
        }
        MitigationLadder.INVENTORY.climb(player, level);
    }

    @Override
    public void tickEnd(RookPlayer player) {
        keysCertain = HeldKeys.certain(player);
        Keys keys = player.keys();
        if (closedMoving && keysCertain && keys.movementKeyDown()) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, "after closing the inventory, " + keys.movementKeys());
        }
        closedMoving = false;
        checkOpen(player);
    }

    // LocalPlayer.handlePortalTransitionEffect closes a screen in the tick it opened, with the keys down again
    private static boolean closedByPortal(RookPlayer player) {
        return PortalContact.mayTouch(player).canBeTrue();
    }
}
