/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.connection;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PongCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.OrderViolation;
import ac.rook.core.player.client.tick.order.TickOrder;
import ac.rook.protocol.packet.common.serverbound.Pong;

public final class PongTick implements PongCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Pong", "Tick", "Sent a pong in the middle of a tick")
            .alertAt(5, 10)
            .gradualMitigations()
            .withoutLastingMitigations();

    @Override
    public void pong(RookPlayer player, Pong packet) {
        TickOrder order = player.tickOrder();
        if (order.broke(OrderViolation.PONG_TICK)) {
            flagAndMitigate(player, MitigationLadder.ATTACK, order.describe(packet));
        }
    }
}
