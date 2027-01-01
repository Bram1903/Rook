/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.rotation;

import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.RotationCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.play.serverbound.vehicle.ServerboundMoveVehicle;
import ac.rook.protocol.packet.type.PacketTypes;
import org.jspecify.annotations.Nullable;

abstract class RotationPacketCheck implements RotationCheck, PacketCheck<ServerboundPacket> {

    @Override
    public final PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.MOVE_VEHICLE, Play.Serverbound.USE_ITEM);
    }

    @Override
    public final void packet(RookPlayer player, ServerboundPacket packet) {
        switch (packet) {
            case UseItem use -> check(player, use.rotation(), MitigationLadder.ITEM_USE);
            case ServerboundMoveVehicle move -> check(player, move.rotation(), MitigationLadder.MOVEMENT);
            default -> {}
        }
    }

    private void check(RookPlayer player, Rotation rotation, MitigationLadder ladder) {
        String cause = cause(rotation);
        if (cause != null) {
            flagAndMitigate(player, ladder, cause);
        }
    }

    @Override
    public final void rotation(RookPlayer player, Rotation rotation) {
        check(player, rotation, MitigationLadder.MOVEMENT);
    }

    abstract @Nullable String cause(Rotation rotation);
}
