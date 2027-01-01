/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.breaking.hands;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.Dig;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.type.PacketTypes;

// Minecraft.startUseItem returns while MultiPlayerGameMode.isDestroying
public final class BreakUse implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Break", "Use", "Used an item while breaking")
            .alertAt(1, 5)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.INTERACT, Play.Serverbound.USE_ITEM, Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        Dig dig = player.dig();
        if (uses(packet) && dig.runningSince(player.ticks().count())) {
            flagAndMitigate(player, MitigationLadder.of(packet), dig.block());
            dig.endIdle(player.ticks().count() + 1);
        }
    }

    private static boolean uses(ServerboundPacket packet) {
        return switch (packet) {
            case UseItem _, UseItemOn _ -> true;
            case Interact interact -> !Interact.Action.ATTACK.equals(interact.action());
            default -> false;
        };
    }
}
