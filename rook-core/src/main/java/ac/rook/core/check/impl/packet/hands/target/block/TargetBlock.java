/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.target.block;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PickTargets;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;

public final class TargetBlock implements TickEndCheck, PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Target", "Block", "Targeted two blocks at once")
            .alertAt(1, 5)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private long block = PickTargets.NO_BLOCK;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION, Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        long target = PickTargets.block(packet);
        if (target == PickTargets.NO_BLOCK) {
            return;
        }
        if (block != PickTargets.NO_BLOCK && target != block) {
            flagAndMitigate(
                    player,
                    MitigationLadder.of(packet),
                    packet.type().identifier().path() + " on a second block in one tick");
        }
        block = target;
    }

    @Override
    public void tickEnd(RookPlayer player) {
        block = PickTargets.NO_BLOCK;
    }
}
