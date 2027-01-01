/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.order.stage;

import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Attack;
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
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPositionRotation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerRotation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerStatusOnly;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.play.serverbound.player.PlayerInput;
import ac.rook.protocol.packet.play.serverbound.player.ServerboundPlayerAbilities;
import ac.rook.protocol.packet.play.serverbound.vehicle.PaddleBoat;
import org.jspecify.annotations.Nullable;

public final class TickStages {

    private TickStages() {}

    public static @Nullable StageSpan of(ServerboundPacket packet, Positions positions) {
        return switch (packet) {
            case Pong _, AcceptTeleportation _, ContainerClick _, ContainerButtonClick _ -> StageSpan.BETWEEN_TICKS;
            case SetCreativeModeSlot _ -> StageSpan.BETWEEN_TICKS_OR_KEYBINDS;
            case ServerboundContainerClose _ -> StageSpan.BETWEEN_TICKS_OR_PLAYER_TICK;
            case Swing _ -> StageSpan.BETWEEN_TICKS_OR_ACTIONS;
            case SetCarriedItem _ -> StageSpan.SELECTED_SLOT;
            case Punch _ -> StageSpan.KEYBINDS_OR_ACTIONS;
            case Attack _, Interact _, UseItem _, UseItemOn _ -> StageSpan.ACTIONS;
            // Minecraft.pickBlock, which does not send the selected slot first
            case PickItemFromBlock _, PickItemFromEntity _ -> StageSpan.KEYBINDS_OR_ACTIONS;
            case PlayerAction action -> playerAction(action.action());
            case PlayerCommand command -> playerCommand(command.action());
            case PlayerInput _, ServerboundPlayerAbilities _, PaddleBoat _ -> StageSpan.PLAYER_TICK;
            case MovePlayerPosition _, MovePlayerStatusOnly _ -> StageSpan.MOVEMENT;
            case MovePlayerPositionRotation _, MovePlayerRotation _ -> move(positions);
            default -> null;
        };
    }

    private static @Nullable StageSpan playerAction(PlayerAction.Action action) {
        if (PlayerAction.Action.SWAP_ITEM_WITH_OFFHAND.equals(action) || PlayerActions.drops(action)) {
            return StageSpan.KEYBINDS;
        }
        if (PlayerAction.Action.RELEASE_USE_ITEM.equals(action) || PlayerAction.Action.STAB.equals(action)) {
            return StageSpan.ACTIONS;
        }
        if (PlayerAction.Action.ABORT_DESTROY_BLOCK.equals(action)) {
            return StageSpan.BETWEEN_TICKS_OR_ACTIONS;
        }
        if (PlayerAction.Action.START_DESTROY_BLOCK.equals(action)) {
            return StageSpan.KEYBINDS_OR_ACTIONS;
        }
        // MultiPlayerGameMode.continueDestroyBlock, which sends the selected slot first
        if (PlayerAction.Action.STOP_DESTROY_BLOCK.equals(action)
                || PlayerAction.Action.CHANGE_DESTROY_DIRECTION.equals(action)) {
            return StageSpan.ACTIONS;
        }
        return null;
    }

    private static @Nullable StageSpan playerCommand(PlayerCommand.Action action) {
        if (PlayerCommand.Action.OPEN_INVENTORY.equals(action)) {
            return StageSpan.KEYBINDS;
        }
        if (PlayerCommand.Action.START_SPRINTING.equals(action) || PlayerCommand.Action.STOP_SPRINTING.equals(action)) {
            return StageSpan.SPRINTING;
        }
        if (PlayerCommand.Action.PRESS_SHIFT_KEY.equals(action)
                || PlayerCommand.Action.RELEASE_SHIFT_KEY.equals(action)
                || PlayerCommand.Action.START_FALL_FLYING.equals(action)
                || PlayerCommand.Action.START_RIDING_JUMP.equals(action)) {
            return StageSpan.PLAYER_TICK;
        }
        return null;
    }

    private static StageSpan move(Positions positions) {
        return switch (positions.moveFromTick()) {
            case TRUE -> StageSpan.MOVEMENT;
            case FALSE -> StageSpan.BETWEEN_TICKS;
            case UNKNOWN -> StageSpan.BETWEEN_TICKS_OR_MOVEMENT;
        };
    }
}
