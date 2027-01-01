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
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.type.PacketTypes;

public final class TargetFace implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Target", "Face", "Clicked a block side that does not exist")
            .alertAt(1, 5)
            .banAt(10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private static final int FACES = 6;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION, Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        int face = face(packet);
        if (face < 0 || face >= FACES) {
            flagAndMitigate(player, MitigationLadder.of(packet), "face " + face);
        }
    }

    // Direction.from3DDataValue wraps a number it does not know around the six
    private static int face(ServerboundPacket packet) {
        return switch (packet) {
            case UseItemOn use -> use.directionId();
            case PlayerAction action -> action.directionId();
            default -> 0;
        };
    }
}
