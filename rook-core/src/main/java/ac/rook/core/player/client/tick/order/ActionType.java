/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.order;

import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Attack;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.play.serverbound.inventory.PickItemFromBlock;
import ac.rook.protocol.packet.play.serverbound.inventory.PickItemFromEntity;

// what Minecraft.handleKeybinds sends for a key
public enum ActionType {
    SWAP,
    DROP,
    ATTACK,
    STAB,
    INTERACT,
    PLACE,
    USE,
    PICK,
    RELEASE,
    START_BREAK,
    CONTINUE_BREAK,
    NONE;

    public static ActionType of(ServerboundPacket packet) {
        return switch (packet) {
            case Attack _ -> ATTACK;
            case Interact interact -> Interact.Action.ATTACK.equals(interact.action()) ? ATTACK : INTERACT;
            case UseItemOn _ -> PLACE;
            case UseItem _ -> USE;
            case PickItemFromBlock _, PickItemFromEntity _ -> PICK;
            case PlayerAction action -> of(action.action());
            default -> NONE;
        };
    }

    public boolean attacks() {
        return this == ATTACK || this == STAB;
    }

    public boolean uses() {
        return this == INTERACT || this == PLACE || this == USE;
    }

    private static ActionType of(PlayerAction.Action action) {
        if (PlayerAction.Action.START_DESTROY_BLOCK.equals(action)) {
            return START_BREAK;
        }
        if (PlayerAction.Action.STOP_DESTROY_BLOCK.equals(action)
                || PlayerAction.Action.CHANGE_DESTROY_DIRECTION.equals(action)) {
            return CONTINUE_BREAK;
        }
        if (PlayerActions.drops(action)) {
            return DROP;
        }
        if (PlayerAction.Action.SWAP_ITEM_WITH_OFFHAND.equals(action)) {
            return SWAP;
        }
        if (PlayerAction.Action.STAB.equals(action)) {
            return STAB;
        }
        return PlayerAction.Action.RELEASE_USE_ITEM.equals(action) ? RELEASE : NONE;
    }
}
