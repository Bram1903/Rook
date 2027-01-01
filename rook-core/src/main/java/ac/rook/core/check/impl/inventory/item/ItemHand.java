/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.item;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.type.PacketTypes;

public final class ItemHand implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Item", "Hand", "Used a hand that does not exist")
            .alertAt(5, 10)
            .banAt(50)
            .gradualMitigations()
            .lastingMitigationsAt(5)
            .withFamily();

    private static final int NONE = 0;
    private static final int OFF_HAND = 1;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.INTERACT, Play.Serverbound.USE_ITEM, Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        int hand = hand(packet);
        if (hand < 0 || hand > OFF_HAND) {
            flagAndMitigate(player, MitigationLadder.of(packet), "hand " + hand);
        }
    }

    // InteractionHand.STREAM_CODEC from 26.3 reads an id it does not know as the main hand
    private static int hand(ServerboundPacket packet) {
        return switch (packet) {
            case UseItem use -> use.handId();
            case UseItemOn use -> use.handId();
            case Interact interact -> {
                Integer sent = interact.handId();
                yield sent == null ? NONE : sent;
            }
            default -> NONE;
        };
    }
}
