/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.order;

import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.Punch;
import ac.rook.protocol.packet.play.serverbound.action.item.Swing;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.PickItemFromBlock;
import ac.rook.protocol.packet.play.serverbound.inventory.PickItemFromEntity;
import ac.rook.protocol.packet.play.serverbound.inventory.ServerboundContainerClose;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCreativeModeSlot;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.ContainerButtonClick;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;

final class PostPackets {

    private PostPackets() {}

    static OrderViolation inTick(ServerboundPacket packet) {
        return switch (packet) {
            case Pong _ -> OrderViolation.PONG_TICK;
            case ContainerClick _, ContainerButtonClick _ -> OrderViolation.INVENTORY_TICK;
            default -> OrderViolation.TELEPORT_TICK;
        };
    }

    static OrderViolation post(ServerboundPacket packet) {
        if (ActionType.of(packet).attacks()) {
            return OrderViolation.POST_ATTACK;
        }
        return switch (packet) {
            case UseItem _, UseItemOn _, Interact _ -> OrderViolation.POST_USE;
            case PlayerAction action -> playerAction(action.action());
            case Swing _, Punch _ -> OrderViolation.POST_SWING;
            case SetCarriedItem _ -> OrderViolation.POST_SLOT;
            case SetCreativeModeSlot _, ServerboundContainerClose _, PickItemFromBlock _, PickItemFromEntity _ ->
                OrderViolation.POST_INVENTORY;
            case PlayerCommand command
            when PlayerCommand.Action.OPEN_INVENTORY.equals(command.action()) -> OrderViolation.POST_INVENTORY;
            default -> OrderViolation.POST_INPUT;
        };
    }

    private static OrderViolation playerAction(PlayerAction.Action action) {
        if (PlayerAction.Action.RELEASE_USE_ITEM.equals(action)) {
            return OrderViolation.POST_USE;
        }
        if (PlayerActions.drops(action) || PlayerAction.Action.SWAP_ITEM_WITH_OFFHAND.equals(action)) {
            return OrderViolation.POST_INVENTORY;
        }
        return OrderViolation.POST_BREAK;
    }
}
