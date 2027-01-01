/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.teleport;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickOrderCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.client.tick.order.OrderViolation;
import ac.rook.protocol.packet.ServerboundPacket;

public final class TeleportTick implements TickOrderCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Teleport", "Tick", "Accepted a teleport in the middle of a tick")
            .alertAt(3, 10)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public OrderViolation orderViolation() {
        return OrderViolation.TELEPORT_TICK;
    }

    @Override
    public MitigationLadder ladder(ServerboundPacket packet) {
        return MitigationLadder.MOVEMENT;
    }
}
