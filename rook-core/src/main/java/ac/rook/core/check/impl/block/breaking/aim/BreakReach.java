/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.breaking.aim;

import ac.rook.core.check.impl.block.BlockHitCheck;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.hit.BlockHit;
import ac.rook.core.player.action.block.hit.BlockHitText;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;

public final class BreakReach implements BlockHitCheck<PlayerAction> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Break", "Reach", "Broke a block out of reach")
            .alertAt(1, 5)
            .banAt(10);

    @Override
    public PacketTypes<PlayerAction> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public boolean checks(PlayerAction packet) {
        return PlayerActions.breaks(packet.action());
    }

    @Override
    public boolean checks(BlockHit hit) {
        return hit.kind().breaks();
    }

    @Override
    public boolean failsAtPacket(BlockHit hit) {
        return hit.outOfReach();
    }

    @Override
    public boolean failsLate(BlockHit hit) {
        return hit.lateOutOfReach();
    }

    @Override
    public void failed(RookPlayer player, BlockHit hit) {
        flagAndMitigate(player, MitigationLadder.BREAK, BlockHitText.reach(hit));
    }
}
