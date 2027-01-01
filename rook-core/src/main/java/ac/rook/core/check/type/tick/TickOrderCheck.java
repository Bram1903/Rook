/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.type.tick;

import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.OrderViolation;
import ac.rook.core.player.client.tick.order.TickOrder;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.type.PacketTypes;

public interface TickOrderCheck extends PacketCheck<ServerboundPacket> {

    OrderViolation orderViolation();

    MitigationLadder ladder(ServerboundPacket packet);

    @Override
    default PacketTypes<ServerboundPacket> packetTypes() {
        return PacketGroups.EVERY;
    }

    @Override
    default void packet(RookPlayer player, ServerboundPacket packet) {
        TickOrder order = player.tickOrder();
        if (order.broke(orderViolation())) {
            flagAndMitigate(player, ladder(packet), order.describe(packet));
        }
    }
}
