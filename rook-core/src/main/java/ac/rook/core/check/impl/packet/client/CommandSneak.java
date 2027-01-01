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
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.input.Input;

// LocalPlayer.sendShiftKeyState, up to 1.21.5: once a tick, and right ahead of the keys it is read from
public final class CommandSneak implements PacketCheck<PlayerCommand>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Command", "Sneak", "Sneaked without pressing the sneak key")
            .alertAt(1, 5)
            .banAt(10);

    private int commands;
    private boolean pressed;

    @Override
    public PacketTypes<PlayerCommand> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_COMMAND);
    }

    @Override
    public void packet(RookPlayer player, PlayerCommand command) {
        boolean presses = PlayerCommand.Action.PRESS_SHIFT_KEY.equals(command.action());
        if (presses || PlayerCommand.Action.RELEASE_SHIFT_KEY.equals(command.action())) {
            commands++;
            pressed = presses;
        }
    }

    @Override
    public void tickEnd(RookPlayer player) {
        if (commands > 1) {
            flagAndMitigate(player, MitigationLadder.PACKET, commands + " in a tick");
        } else if (commands == 1 && player.keys().down(Input::shift) == TriState.of(!pressed)) {
            flagAndMitigate(player, MitigationLadder.PACKET, pressed ? "press" : "release");
        }
        commands = 0;
    }
}
