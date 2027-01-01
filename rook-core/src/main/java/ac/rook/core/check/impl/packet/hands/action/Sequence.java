/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.action;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.type.PacketTypes;

public final class Sequence implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Sequence", "Sent block sequences out of order")
            .alertAt(3, 10)
            .banAt(15)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION, Play.Serverbound.USE_ITEM, Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        switch (packet) {
            case UseItem use -> sequence(player, packet, use.sequence());
            case UseItemOn use -> sequence(player, packet, use.sequence());
            case PlayerAction action
            when PlayerActions.breaks(action.action()) -> sequence(player, packet, action.sequence());
            case PlayerAction action
            when action.sequence() != 0 ->
                flagAndMitigate(
                        player,
                        MitigationLadder.of(packet),
                        "sequence " + action.sequence() + " on an action without one");
            default -> {}
        }
    }

    private void sequence(RookPlayer player, ServerboundPacket packet, int sequence) {
        if (player.world().predictionSequence().inOrder().isFalse()) {
            flagAndMitigate(player, MitigationLadder.of(packet), "sequence " + sequence);
        }
    }
}
