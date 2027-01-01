/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.timer;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PongCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.clock.speed.SlowClock;
import ac.rook.protocol.packet.common.serverbound.Pong;

public final class TimerSlow implements PongCheck {

    public static final CheckInfo INFO = CheckInfo.of(CheckCategory.TIMER, "Timer", "Slow", "Game ran too slow")
            .alertAt(3, 10)
            .banAt(20);

    @Override
    public void pong(RookPlayer player, Pong packet) {
        SlowClock slowClock = player.ticks().clock().slowClock();
        if (slowClock != null) {
            flagAndMitigate(player, MitigationLadder.SETBACK, slowClock.details());
        }
    }
}
