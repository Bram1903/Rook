/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.movement.vehicle.steering;

import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.vehicle.mount.Steering;
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.vehicle.ServerboundMoveVehicle;
import ac.rook.protocol.packet.type.PacketTypes;

abstract class SteeringCheck implements PacketCheck<ServerboundMoveVehicle> {

    abstract TriState cannotSteer(Steering steering);

    @Override
    public final PacketTypes<ServerboundMoveVehicle> packetTypes() {
        return PacketTypes.of(Play.Serverbound.MOVE_VEHICLE);
    }

    @Override
    public final void packet(RookPlayer player, ServerboundMoveVehicle packet) {
        Steering steering = player.steering();
        if (cannotSteer(steering).isTrue()) {
            flagAndMitigate(player, MitigationLadder.MOVEMENT, steering.mountName());
        }
    }
}
