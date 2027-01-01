/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.breaking.aim;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;

public final class BreakBorder implements PacketCheck<PlayerAction> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Break", "Border", "Broke a block outside the world border")
            .alertAt(3, 10)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<PlayerAction> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, PlayerAction action) {
        if (PlayerAction.Action.START_DESTROY_BLOCK.equals(action.action())
                && player.world().border().certainlyOutside(action.x(), action.z())) {
            flagAndMitigate(player, MitigationLadder.BREAK, PlayerActions.position(action));
        }
    }
}
