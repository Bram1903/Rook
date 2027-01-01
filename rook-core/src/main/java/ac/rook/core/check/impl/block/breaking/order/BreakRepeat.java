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
import ac.rook.core.player.action.block.dig.RepeatedDig;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;

public final class BreakRepeat implements PacketCheck<PlayerAction> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Break", "Repeat", "Started breaking the same block twice")
            .alertAt(1, 5)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<PlayerAction> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, PlayerAction action) {
        if (player.mayBeCreative()) {
            return;
        }
        RepeatedDig repeated = player.dig().repeated();
        boolean start = PlayerAction.Action.START_DESTROY_BLOCK.equals(action.action());
        boolean change = PlayerAction.Action.CHANGE_DESTROY_DIRECTION.equals(action.action());
        if (start && repeated.start() || change && repeated.change()) {
            String details = (start ? "start" : "side") + " of " + PlayerActions.position(action);
            flagAndMitigate(player, MitigationLadder.BREAK, details);
        }
    }
}
