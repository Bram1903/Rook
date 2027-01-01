/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.breaking.order;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.Dig;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.item.component.DataComponentType;
import org.jspecify.annotations.Nullable;

public final class BreakItem implements PacketCheck<ServerboundPacket>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Break", "Item", "Broke a block with an item that cannot break it")
            .alertAt(3, 10)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private @Nullable String startedWithSpear; // the block, until the slot sent in the next tick is known

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION, Play.Serverbound.SET_CARRIED_ITEM);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        switch (packet) {
            case PlayerAction action -> playerAction(player, action);
            case SetCarriedItem _ when player.dig().mayBreakInstantly() -> startedWithSpear = null;
            default -> {}
        }
    }

    private void playerAction(RookPlayer player, PlayerAction packet) {
        ActionType action = ActionType.of(packet);
        if (action == ActionType.CONTINUE_BREAK && pierces(player)) {
            flagAndMitigate(player, MitigationLadder.BREAK, "using a spear");
        } else if (action == ActionType.START_BREAK && blockActionRestricted(player)) {
            flagAndMitigate(player, MitigationLadder.BREAK, "not allowed in adventure mode");
        }
    }

    // MultiPlayerGameMode.startDestroyBlock, a break already started goes on in any game mode
    private static boolean blockActionRestricted(RookPlayer player) {
        return player.gameMode().is(GameMode.ADVENTURE).isTrue()
                && player.inventory().hotbarHas(DataComponentType.CAN_BREAK).isFalse();
    }

    // MultiPlayerGameMode.startDestroyBlock sends no selected slot, continueDestroyBlock behind it does. A block that
    // breaks at once has no continueDestroyBlock, and its slot comes in the next tick
    @Override
    public void tickEnd(RookPlayer player) {
        if (startedWithSpear != null) {
            flagAndMitigate(player, MitigationLadder.BREAK, startedWithSpear + " with a spear");
        }
        Dig dig = player.dig();
        startedWithSpear = dig.startedToBreak() && pierces(player) ? dig.block() : null;
    }

    // Minecraft.startAttack and continueAttack
    private static boolean pierces(RookPlayer player) {
        return player.user().protocol().isAtLeast(Release.V1_21_11)
                && player.inventory().selectedPierces().isTrue();
    }
}
