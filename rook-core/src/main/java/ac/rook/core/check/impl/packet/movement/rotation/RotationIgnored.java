/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.rotation;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PongCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.common.serverbound.Pong;

public final class RotationIgnored implements PongCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Rotation", "Ignored", "Ignored a rotation set by the server")
            .alertAt(1, 5)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private long ignored;

    @Override
    public void pong(RookPlayer player, Pong packet) {
        long now = player.pendingRotations().ignored();
        if (now > ignored) {
            ignored = now;
            flagAndMitigate(player, MitigationLadder.ATTACK);
        }
    }
}
