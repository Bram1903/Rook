/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.connection;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.latency.blink.CombatBursts;

import java.util.Locale;

public final class FakeLag implements TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(CheckCategory.CONNECTION, "Fake Lag", "Delayed packets in combat")
            .asHeuristic()
            .alertAt(3, 10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private static final double SUSPICIOUS = Math.log(1.0E3); // one in as many by chance, which is no flag
    private static final double CERTAIN = Math.log(1.0E5);

    private final CombatBursts bursts = new CombatBursts();

    @Override
    public void tickEnd(RookPlayer player) {
        if (!bursts.tickEnd(player, player.checks().nanos()) || bursts.evidence() < SUSPICIOUS) {
            return;
        }
        if (bursts.evidence() < CERTAIN) {
            MitigationLadder.COMBAT.climb(player, level(player));
            return;
        }
        String details = String.format(Locale.ROOT, "evidence %.1f of %.1f", bursts.evidence(), CERTAIN);
        bursts.lowerTo(SUSPICIOUS);
        flagAndMitigate(player, MitigationLadder.COMBAT, details);
    }

    private static int level(RookPlayer player) {
        return player.violations()
                .level(player.checks().calling(), player.checks().nanos());
    }
}
