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
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.vehicle.ServerboundMoveVehicle;
import ac.rook.protocol.packet.type.PacketTypes;

public final class VehicleLimit implements PacketCheck<ServerboundMoveVehicle> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.MOVEMENT, "Vehicle", "Limit", "Moved a vehicle twice in one tick")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    public PacketTypes<ServerboundMoveVehicle> packetTypes() {
        return PacketTypes.of(Play.Serverbound.MOVE_VEHICLE);
    }

    @Override
    public void packet(RookPlayer player, ServerboundMoveVehicle packet) {
        if (player.vehicle().moves().count().overLimit()) {
            flagAndMitigate(player, MitigationLadder.MOVEMENT);
        }
    }
}
