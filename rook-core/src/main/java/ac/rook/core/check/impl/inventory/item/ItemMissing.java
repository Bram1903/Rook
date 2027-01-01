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
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;

public final class ItemMissing implements PacketCheck<UseItem> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Item", "Missing", "Used an item from an empty hand")
            .alertAt(5, 10)
            .banAt(50)
            .gradualMitigations()
            .lastingMitigationsAt(5)
            .withFamily();

    @Override
    public PacketTypes<UseItem> packetTypes() {
        return PacketTypes.of(Play.Serverbound.USE_ITEM);
    }

    @Override
    public void packet(RookPlayer player, UseItem use) {
        if (player.inventory().usingItem().usedHandEmpty().isTrue()) {
            flagAndMitigate(player, MitigationLadder.ITEM_USE, hand(use.hand()));
        }
    }

    private static String hand(InteractionHand hand) {
        return InteractionHand.OFF_HAND.equals(hand) ? "off hand" : "main hand";
    }
}
