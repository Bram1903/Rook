/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.latency;

import java.util.concurrent.TimeUnit;

final class SteadyLatency {

    private static final long RISE_PER_MINUTE = TimeUnit.MILLISECONDS.toNanos(100);
    private static final long MIN_MARGIN = TimeUnit.MILLISECONDS.toNanos(50);
    private static final long MAX_MARGIN = TimeUnit.MILLISECONDS.toNanos(150);
    private static final double LOWER_QUARTILE = 0.25;
    private static final double UPPER_QUARTILE = 0.75;
    private static final int MIN_SECONDS = 10;
    private static final int MIN_BASELINE_SECONDS = 3; // a player who just joined holds back nothing for longer
    private static final int RECENT_SECONDS = 5;
    private static final long NOT_STARTED = Long.MIN_VALUE;
    private static final long NOT_MEASURED = -1;

    private final LatencyHistory minAges = new LatencyHistory();
    private final LatencyHistory maxAges = new LatencyHistory();
    private long secondStart = NOT_STARTED;
    private long secondMin;
    private long secondMax;
    private long recentMin = Long.MAX_VALUE;
    private volatile long steady = NOT_MEASURED;
    private long high;

    void sample(long viewAge, long nanos) {
        if (secondStart == NOT_STARTED) {
            startSecond(viewAge, nanos);
            return;
        }
        secondMin = Math.min(secondMin, viewAge);
        secondMax = Math.max(secondMax, viewAge);
        long passed = nanos - secondStart;
        if (passed < TimeUnit.SECONDS.toNanos(1)) {
            return;
        }
        minAges.add(secondMin);
        maxAges.add(secondMax);
        recentMin = minAges.minOfNewest(RECENT_SECONDS);
        startSecond(viewAge, nanos);
        long rise = minAges.count() <= MIN_SECONDS
                ? Long.MAX_VALUE / 2
                : RISE_PER_MINUTE * passed / TimeUnit.MINUTES.toNanos(1);
        steady = Math.min(minAges.quantile(LOWER_QUARTILE), steady + rise);
        high = Math.min(maxAges.quantile(UPPER_QUARTILE), high + rise);
    }

    private void startSecond(long viewAge, long nanos) {
        secondStart = nanos;
        secondMin = viewAge;
        secondMax = viewAge;
    }

    boolean measured() {
        return steady != NOT_MEASURED;
    }

    long nanos() {
        return steady;
    }

    // a latency that rose and stayed counts at once, as it lasts through every second
    long baseline(long fallback) {
        if (minAges.count() < MIN_BASELINE_SECONDS) {
            return fallback;
        }
        return Math.max(steady, Math.min(secondMin, recentMin));
    }

    long maxPending(long fallback) {
        if (minAges.count() < MIN_SECONDS) {
            return fallback;
        }
        return baseline(fallback) + margin();
    }

    private long margin() {
        return Math.clamp(high - steady, MIN_MARGIN, MAX_MARGIN);
    }

    long compensation(long max) {
        if (minAges.count() < MIN_SECONDS) {
            return max;
        }
        return Math.min(max, steady + margin());
    }
}
