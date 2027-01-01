/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.client;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.entity.TeleportToEntity;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.mode.GameMode;

public final class SpectatorTeleport implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Spectator", "Teleport", "Used the spectator teleport outside spectator mode")
            .alertAt(3, 10)
            .banAt(20);

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(
                Play.Serverbound.SPECTATE_ENTITY,
                Play.Serverbound.SPECTATOR_ACTION,
                Play.Serverbound.TELEPORT_TO_ENTITY);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (spectator(player, packet).isFalse()) {
            flagAndMitigate(player, MitigationLadder.MOVEMENT);
        }
    }

    // the spectator menu opens for Player.isSpectator, which is in the player's own tab entry
    private static TriState spectator(RookPlayer player, ServerboundPacket packet) {
        return packet instanceof TeleportToEntity
                ? player.playerInfos().spectator()
                : player.gameMode().is(GameMode.SPECTATOR);
    }
}
