/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.movement.vehicle.motion;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;

// LocalPlayer.tick, a passenger sends its rotation alone
public final class VehiclePosition implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.MOVEMENT, "Vehicle", "Position", "Moved separately from the vehicle while riding")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.MOVE_PLAYER_POS, Play.Serverbound.MOVE_PLAYER_POS_ROT);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        boolean fromTick = player.positions().moveFromTick().isTrue();
        if (fromTick && player.vehicle().riding().isTrue()) {
            flagAndMitigate(player, MitigationLadder.MOVEMENT);
        }
    }
}
