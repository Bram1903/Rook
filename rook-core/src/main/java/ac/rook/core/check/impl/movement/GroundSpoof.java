/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.movement;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.result.OnGround;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayer;
import ac.rook.protocol.packet.play.serverbound.vehicle.ServerboundMoveVehicle;
import ac.rook.protocol.packet.type.PacketTypes;

public final class GroundSpoof implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.MOVEMENT, "GroundSpoof", "Spoofed the onGround state")
            .alertAt(5, 10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.MOVE_PLAYER, Play.Serverbound.MOVE_VEHICLE);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        OnGround onGround = player.simulation().onGround();
        if (onGround(packet) && onGround.valid().isFalse()) {
            flagAndMitigate(player, MitigationLadder.GROUND, onGround.details());
        }
    }

    private static boolean onGround(ServerboundPacket packet) {
        return switch (packet) {
            case MovePlayer move -> move.onGround();
            case ServerboundMoveVehicle move -> move.onGround();
            default -> false;
        };
    }
}
