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
import ac.rook.core.player.replica.status.health.RespawnScreen;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.ClientCommand;
import ac.rook.protocol.packet.type.PacketTypes;

public final class CommandRespawn implements PacketCheck<ClientCommand> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Command", "Respawn", "Respawned while alive or too soon")
            .alertAt(1, 5)
            .banAt(20);

    @Override
    public PacketTypes<ClientCommand> packetTypes() {
        return PacketTypes.of(Play.Serverbound.CLIENT_COMMAND);
    }

    @Override
    public void packet(RookPlayer player, ClientCommand command) {
        if (!ClientCommand.Action.PERFORM_RESPAWN.equals(command.action())) {
            return;
        }
        RespawnScreen screen = player.health().respawnScreen();
        if (!screen.mayBeOpen()) {
            flagAndMitigate(player, MitigationLadder.PACKET, "still alive");
        } else if (screen.buttonsInactive()) {
            flagAndMitigate(player, MitigationLadder.PACKET, "before the respawn button was active");
        }
    }
}
