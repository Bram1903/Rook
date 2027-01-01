/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.slot;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.OrderViolation;
import ac.rook.core.player.client.tick.order.TickOrder;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.type.PacketTypes;

public final class SlotUse implements PacketCheck<SetCarriedItem> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Slot", "Use", "Used an item before switching slot")
            .alertAt(1, 5)
            .banAt(3)
            .withFamily();

    @Override
    public PacketTypes<SetCarriedItem> packetTypes() {
        return PacketTypes.of(Play.Serverbound.SET_CARRIED_ITEM);
    }

    @Override
    public void packet(RookPlayer player, SetCarriedItem packet) {
        TickOrder order = player.tickOrder();
        if (!order.broke(OrderViolation.SLOT_USE)) {
            return;
        }
        MitigationLadder use = order.placedThisTick() ? MitigationLadder.PLACE : MitigationLadder.ITEM_USE;
        flagAndMitigate(player, MitigationLadder.SLOT, use, order.describe(packet));
    }
}
