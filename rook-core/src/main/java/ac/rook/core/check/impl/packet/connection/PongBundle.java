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
import ac.rook.protocol.packet.common.serverbound.Pong;

// ClientPacketListener.handleBundlePacket handles every packet of a bundle before the client goes on
public final class PongBundle implements PongCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Pong", "Bundle", "Ended a tick in the middle of a packet bundle")
            .alertAt(1, 5)
            .banAt(10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public void pong(RookPlayer player, Pong packet) {
        if (player.transactions().tickInBundle()) {
            flagAndMitigate(player, MitigationLadder.SETBACK, MitigationLadder.ATTACK, "");
        }
    }
}
