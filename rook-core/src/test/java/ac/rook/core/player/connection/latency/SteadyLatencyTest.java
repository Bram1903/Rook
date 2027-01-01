/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.latency;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SteadyLatencyTest {

    private static final long MILLISECOND = 1_000_000L;
    private static final long TICK = 50 * MILLISECOND;

    private final SteadyLatency steady = new SteadyLatency();
    private long now;

    @Test
    void aLatencyThatRoseAndStaysIsSteadyWithinSeconds() {
        play(30, 100, 100);

        play(8, 300, 300);

        assertThat(steady.maxPending(0)).isGreaterThan(300 * MILLISECOND);
    }

    @Test
    void aDelayThatComesAndGoesIsNoSteadyLatency() {
        play(30, 100, 100);

        play(8, 300, 100);

        assertThat(steady.maxPending(0)).isLessThan(300 * MILLISECOND);
    }

    @Test
    void aSteadyConnectionHasAMarginOfFiftyMilliseconds() {
        play(30, 100, 100);

        assertThat(steady.baseline(0)).isEqualTo(100 * MILLISECOND);
        assertThat(steady.maxPending(0)).isEqualTo(150 * MILLISECOND);
        assertThat(steady.compensation(500 * MILLISECOND)).isEqualTo(150 * MILLISECOND);
    }

    @Test
    void anUnsteadyOneHasAsMuchAsItChangesUpToAHundredAndFifty() {
        play(30, 200, 100);
        assertThat(steady.maxPending(0)).isEqualTo(200 * MILLISECOND);

        play(60, 900, 100);
        assertThat(steady.maxPending(0)).isEqualTo(250 * MILLISECOND);
    }

    @Test
    void theCompensationEndsAtItsMaximumForAHighLatency() {
        play(30, 1_000, 1_000);

        assertThat(steady.baseline(0)).isEqualTo(1_000 * MILLISECOND);
        assertThat(steady.compensation(500 * MILLISECOND)).isEqualTo(500 * MILLISECOND);
    }

    @Test
    void aRiseCountsOnceItLastedFiveSeconds() {
        play(30, 100, 100);

        play(4, 400, 400);
        assertThat(steady.baseline(0)).isEqualTo(100 * MILLISECOND);

        play(2, 400, 400);
        assertThat(steady.baseline(0)).isEqualTo(400 * MILLISECOND);
    }

    // a delay turned on for combat
    @Test
    void aDelayOfPartOfAMinuteCompensatesNothingAndOneThatStaysGrowsInSlowly() {
        play(60, 100, 100);

        play(40, 400, 400);
        assertThat(steady.compensation(500 * MILLISECOND)).isEqualTo(150 * MILLISECOND);

        play(60, 400, 400);
        assertThat(steady.compensation(500 * MILLISECOND)).isBetween(230 * MILLISECOND, 250 * MILLISECOND);
    }

    @Test
    void aPlayerWhoJustJoinedHasTheMostUntilItIsMeasured() {
        play(3, 100, 100);
        assertThat(steady.baseline(700 * MILLISECOND)).isEqualTo(700 * MILLISECOND);
        play(1, 100, 100);
        assertThat(steady.baseline(700 * MILLISECOND)).isEqualTo(100 * MILLISECOND);

        play(6, 100, 100);
        assertThat(steady.maxPending(700 * MILLISECOND)).isEqualTo(700 * MILLISECOND);
        assertThat(steady.compensation(500 * MILLISECOND)).isEqualTo(500 * MILLISECOND);
        play(1, 100, 100);
        assertThat(steady.maxPending(700 * MILLISECOND)).isEqualTo(150 * MILLISECOND);
        assertThat(steady.compensation(500 * MILLISECOND)).isEqualTo(150 * MILLISECOND);
    }

    private void play(int seconds, int millis, int onceASecond) {
        for (int tick = 0; tick < seconds * 20; tick++) {
            now += TICK;
            steady.sample((tick % 20 == 10 ? onceASecond : millis) * MILLISECOND, now);
        }
    }
}
