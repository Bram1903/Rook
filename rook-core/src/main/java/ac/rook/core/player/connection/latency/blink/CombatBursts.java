/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.latency.blink;

import ac.rook.core.player.RookPlayer;

// whether the ticks that come at once depend on the combat. A bad connection knows neither when the player hits nor
// where the target is. Two of Wald's sequential tests, each of on purpose against by chance
public final class CombatBursts {

    private static final double ON_A_HIT = 0.7; // how many bursts start or end on one on purpose
    private static final double CLOSER = 0.6;
    private static final double MAX_CLOSER = 1.5;
    private static final double VARIANCE = 0.8; // of what a burst gains by chance

    private final HitTiming hits = new HitTiming();
    private final TargetApproach targetApproach = new TargetApproach();

    // each the logarithm of how many times likelier on purpose is
    private double onHits;
    private double closer;

    private int lastBurst;

    public boolean tickEnd(RookPlayer player, long nanos) {
        boolean inCombat = player.combat().ongoing(nanos);
        int burst = player.latency().blink().burst();
        boolean ended = burst == 1 && lastBurst >= Blink.MIN_BURST;
        boolean counted = ended && inCombat && player.latency().measurable(nanos);
        hits.tick(player.combat().lastAttack(), nanos);
        if (counted) {
            weighHits();
            weighApproach();
        }
        if (burst == 1) {
            hits.start();
            targetApproach.start();
        }
        targetApproach.tick(player, inCombat);
        lastBurst = burst;
        return counted;
    }

    private void weighHits() {
        double byChance = hits.byChance();
        if (byChance < ON_A_HIT) {
            double likelihoodRatio = hits.onHit() ? ON_A_HIT / byChance : (1.0 - ON_A_HIT) / (1.0 - byChance);
            onHits = Math.max(0.0, onHits + Math.log(likelihoodRatio));
        }
    }

    private void weighApproach() {
        double gained = Math.clamp(targetApproach.overBaseline(), -MAX_CLOSER, MAX_CLOSER);
        closer = Math.max(0.0, closer + (gained - CLOSER / 2.0) * CLOSER / VARIANCE);
    }

    public double evidence() {
        return onHits + closer;
    }

    public void lowerTo(double evidence) {
        double factor = evidence / evidence();
        onHits *= factor;
        closer *= factor;
    }
}
