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
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;

// LocalPlayer.isHandsBusy, from the keys of the tick before
public final class VehicleRowing implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.MOVEMENT, "Vehicle", "Rowing", "Used their hands while rowing a boat")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(
                Play.Serverbound.ATTACK,
                Play.Serverbound.INTERACT,
                Play.Serverbound.USE_ITEM,
                Play.Serverbound.USE_ITEM_ON,
                Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (packet instanceof PlayerAction action && !PlayerAction.Action.STAB.equals(action.action())) {
            return; // Minecraft.continueAttack breaks on with busy hands
        }
        if (player.vehicle().moves().rowing().handsBusy(player.vehicle())
                && player.keys().movementKeyDown()) {
            flagAndMitigate(player, MitigationLadder.of(packet), player.keys().movementKeys());
        }
    }
}
