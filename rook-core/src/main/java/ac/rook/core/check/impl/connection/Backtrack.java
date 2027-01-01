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
import ac.rook.core.player.connection.latency.target.LatencySamples;
import ac.rook.core.player.connection.latency.target.TargetLatency;

import java.util.Locale;

// a connection does not know which way a target runs, so its latency is the same whether the target moves away or comes
// closer
public final class Backtrack implements TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.CONNECTION, "Backtrack", "Delayed packets while targets moved away")
            .asHeuristic()
            .alertAt(3, 10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private static final int MIN_STRETCHES = 10;
    private static final double MIN_DIFFERENCE = 40.0;
    private static final double MIN_ERRORS = 3.5;

    private final TargetLatency latency = new TargetLatency();

    @Override
    public void tickEnd(RookPlayer player) {
        if (!latency.tickEnd(player, player.checks().nanos()) || !higherAway()) {
            return;
        }
        String details = String.format(
                Locale.ROOT,
                "%.0f ms when moving away, %.0f ms when moving closer",
                latency.away().mean(),
                latency.closer().mean());
        latency.clear();
        flagAndMitigate(player, MitigationLadder.COMBAT, details);
    }

    private boolean higherAway() {
        LatencySamples away = latency.away();
        LatencySamples closer = latency.closer();
        if (away.count() < MIN_STRETCHES || closer.count() < MIN_STRETCHES) {
            return false;
        }
        double difference = away.mean() - closer.mean();
        double error = Math.sqrt(away.squaredError() + closer.squaredError());
        return difference >= MIN_DIFFERENCE && difference >= MIN_ERRORS * error;
    }
}
