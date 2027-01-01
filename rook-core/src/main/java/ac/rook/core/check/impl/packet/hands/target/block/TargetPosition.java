/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.target.block;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;

// every such action is sent with BlockPos.ZERO and Direction.DOWN
public final class TargetPosition implements PacketCheck<PlayerAction> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Target", "Position", "Sent a block position with an action that has none")
            .alertAt(1, 5)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<PlayerAction> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, PlayerAction action) {
        if (PlayerActions.digs(action.action())) {
            return;
        }
        boolean none = action.x() == 0 && action.y() == 0 && action.z() == 0;
        if (!none || !Direction.DOWN.equals(action.direction())) {
            String details = action.action().name() + " at " + PlayerActions.position(action);
            flagAndMitigate(player, MitigationLadder.of(action), details);
        }
    }
}
