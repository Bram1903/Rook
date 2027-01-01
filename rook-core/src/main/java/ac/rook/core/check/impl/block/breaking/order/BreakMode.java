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
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.mode.GameMode;

public final class BreakMode implements PacketCheck<PlayerAction> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Break", "Mode", "Broke a block in the wrong game mode")
            .alertAt(1, 5)
            .banAt(10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<PlayerAction> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, PlayerAction packet) {
        ActionType action = ActionType.of(packet);
        if (action == ActionType.START_BREAK
                && player.gameMode().is(GameMode.SPECTATOR).isTrue()) {
            flagAndMitigate(player, MitigationLadder.BREAK, "spectator");
        } else if (action == ActionType.CONTINUE_BREAK && sendsStarts(player, packet)) {
            flagAndMitigate(player, MitigationLadder.BREAK, "creative");
        }
    }

    // MultiPlayerGameMode.continueDestroyBlock sends a start for every block in creative
    private static boolean sendsStarts(RookPlayer player, PlayerAction packet) {
        return player.gameMode().is(GameMode.CREATIVE).isTrue()
                && player.abilities().instabuild().is(true).isTrue()
                && player.world()
                        .border()
                        .isWithinBounds(packet.x(), packet.z())
                        .isTrue();
    }
}
