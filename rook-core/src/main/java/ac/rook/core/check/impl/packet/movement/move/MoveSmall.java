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
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;

public final class MoveSmall implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Move", "Small", "Sent a movement smaller than vanilla sends")
            .alertAt(1, 5)
            .gradualMitigations()
            .withoutLastingMitigations();

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.MOVE_PLAYER_POS, Play.Serverbound.MOVE_PLAYER_POS_ROT);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        Positions positions = player.positions();
        if (positions.moveFromTick().isTrue()
                && !positions.reminderDue()
                && !positions.previous().atAcceptedPosition()
                && !positions.movedEnough()) {
            flagAndMitigate(
                    player,
                    MitigationLadder.MOVEMENT,
                    positions.ticksSincePosition() + " ticks after the previous position");
        }
    }
}
