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
import ac.rook.protocol.packet.play.serverbound.move.MovePlayer;
import ac.rook.protocol.packet.type.PacketTypes;

public final class MoveLimit implements PacketCheck<MovePlayer> {

    public static final CheckInfo INFO = CheckInfo.of(CheckCategory.PACKET, "Move", "Limit", "Sent too many movements")
            .alertAt(3, 10)
            .banAt(10);

    @Override
    public PacketTypes<MovePlayer> packetTypes() {
        return Play.Serverbound.MOVE_PLAYER;
    }

    @Override
    public void packet(RookPlayer player, MovePlayer packet) {
        if (player.positions().moveOverLimit()) {
            flagAndMitigate(
                    player, MitigationLadder.MOVEMENT, player.positions().movesThisTick() + " movements in one tick");
        }
    }
}
