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
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.type.PacketTypes;

// InBedChatScreen, which Minecraft.tick closes on the first tick the player is awake
public final class CommandWake implements PacketCheck<PlayerCommand>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Command", "Wake", "Left a bed without being in one")
            .alertAt(1, 5)
            .banAt(10);

    private boolean mayHaveSlept;

    @Override
    public PacketTypes<PlayerCommand> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_COMMAND);
    }

    @Override
    public void packet(RookPlayer player, PlayerCommand command) {
        if (PlayerCommand.Action.STOP_SLEEPING.equals(command.action()) && !mayHaveSlept && !maySleep(player)) {
            flagAndMitigate(player, MitigationLadder.PACKET);
        }
    }

    @Override
    public void tickEnd(RookPlayer player) {
        mayHaveSlept = maySleep(player);
    }

    private static boolean maySleep(RookPlayer player) {
        return player.flags().sleeping().is(true).canBeTrue();
    }
}
