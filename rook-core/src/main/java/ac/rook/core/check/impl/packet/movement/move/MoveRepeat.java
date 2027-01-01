/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.move;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerStatusOnly;
import ac.rook.protocol.packet.type.PacketTypes;

public final class MoveRepeat implements PacketCheck<MovePlayerStatusOnly> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Move", "Repeat", "Sent the same ground status twice")
            .alertAt(1, 5)
            .banAt(3);

    @Override
    public PacketTypes<MovePlayerStatusOnly> packetTypes() {
        return PacketTypes.of(Play.Serverbound.MOVE_PLAYER_STATUS_ONLY);
    }

    @Override
    public void packet(RookPlayer player, MovePlayerStatusOnly status) {
        if (player.positions().lastStatus().repeated()) {
            flagAndMitigate(
                    player, MitigationLadder.PACKET, status.onGround() ? "on ground twice" : "in the air twice");
        }
    }
}
