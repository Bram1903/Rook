/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.timer;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.clock.speed.FastClock;

public final class TimerFast implements TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(CheckCategory.TIMER, "Timer", "Fast", "Game ran too fast")
            .alertAt(3, 10)
            .banAt(10);

    @Override
    public void tickEnd(RookPlayer player) {
        FastClock fastClock = player.ticks().clock().fastClock();
        if (fastClock != null) {
            flagAndMitigate(player, MitigationLadder.TICK, fastClock.details());
        }
    }
}
