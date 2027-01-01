/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.menu;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;

public final class MenuOperator implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Menu", "Operator", "Used an operator screen without being an operator")
            .alertAt(5, 10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(
                Play.Serverbound.CHANGE_DIFFICULTY,
                Play.Serverbound.CHANGE_GAME_MODE,
                Play.Serverbound.JIGSAW_GENERATE,
                Play.Serverbound.LOCK_DIFFICULTY,
                Play.Serverbound.SET_COMMAND_BLOCK,
                Play.Serverbound.SET_COMMAND_MINECART,
                Play.Serverbound.SET_GAME_RULE,
                Play.Serverbound.SET_JIGSAW_BLOCK,
                Play.Serverbound.SET_STRUCTURE_BLOCK,
                Play.Serverbound.SET_TEST_BLOCK,
                Play.Serverbound.TEST_INSTANCE_BLOCK_ACTION);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (!player.operatorHistory().everGamemaster()) {
            flagAndMitigate(
                    player,
                    MitigationLadder.INVENTORY,
                    packet.type().identifier().toString());
        }
    }
}
