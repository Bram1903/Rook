/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.swing;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.mode.GameMode;

// Minecraft.startAttack swings at what the tick's one pick met, and nothing until the next tick after a miss
public final class SwingMissed implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Swing", "Missed", "Attacked in the tick of a missed swing")
            .alertAt(3, 10)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketGroups.ACTIONS;
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        ActionType action = ActionType.of(packet);
        if ((action.attacks() || action == ActionType.START_BREAK)
                && player.tickOrder().emptySwings().count() > 0
                && player.gameMode().is(GameMode.SPECTATOR).isFalse()) {
            flagAndMitigate(player, MitigationLadder.of(packet));
        }
    }
}
