/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.sprint;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.status.flags.Flags;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.type.PacketTypes;

public final class SprintLimit implements PacketCheck<PlayerCommand> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Sprint", "Limit", "Toggled sprinting too often")
            .alertAt(3, 10)
            .gradualMitigations()
            .withoutLastingMitigations();

    @Override
    public PacketTypes<PlayerCommand> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_COMMAND);
    }

    @Override
    public void packet(RookPlayer player, PlayerCommand command) {
        if (Flags.changesSprinting(command) && player.flags().sprintOverLimit()) {
            flagAndMitigate(
                    player,
                    MitigationLadder.SPRINT,
                    player.flags().sprintChangesThisTick() + " sprint changes in one tick");
        }
    }
}
