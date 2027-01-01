/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.input;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerInput;
import ac.rook.protocol.packet.type.PacketTypes;

public final class InputLimit implements PacketCheck<PlayerInput> {

    public static final CheckInfo INFO = CheckInfo.of(CheckCategory.PACKET, "Input", "Limit", "Sent too many inputs")
            .alertAt(1, 5)
            .banAt(10);

    @Override
    public PacketTypes<PlayerInput> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_INPUT);
    }

    @Override
    public void packet(RookPlayer player, PlayerInput packet) {
        if (player.keys().inputOverLimit()) {
            flagAndMitigate(player, MitigationLadder.SETBACK, player.keys().inputsThisTick() + " inputs in one tick");
        }
    }
}
