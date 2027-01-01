/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.latency.blink;

import ac.rook.core.player.action.combat.Combat;

final class HitTiming {

    private static final int EDGES = 2;
    private static final double MIN_RATE = 0.1; // a sword hits every tenth tick or later
    private static final double RECENT_TICKS = 10.0;
    private static final double STEADY_TICKS = 40.0;

    private double recentRate;
    private double steadyRate;
    private boolean hit;
    private boolean lastHit;
    private boolean sentEarly;
    private boolean startedOnHit;
    private long lastAttack = Combat.NEVER;
    private long lastTickEnd;

    void tick(long attack, long nanos) {
        addToRates();
        lastHit = hit;
        hit = attack != lastAttack; // also one that a limit cancelled
        // the hit left at once and the rest of its tick did not, unlike in a game that froze
        sentEarly = hit && attack - lastTickEnd < Blink.MAX_BURST_GAP;
        lastAttack = attack;
        lastTickEnd = nanos;
    }

    private void addToRates() {
        double hits = hit ? 1.0 : 0.0;
        recentRate += (hits - recentRate) / RECENT_TICKS;
        steadyRate += (hits - steadyRate) / STEADY_TICKS;
    }

    void start() {
        startedOnHit = sentEarly;
    }

    boolean onHit() {
        return startedOnHit || lastHit || sentEarly;
    }

    double byChance() {
        double rate = Math.max(MIN_RATE, Math.max(recentRate, steadyRate));
        return 1.0 - Math.pow(1.0 - rate, EDGES);
    }
}
