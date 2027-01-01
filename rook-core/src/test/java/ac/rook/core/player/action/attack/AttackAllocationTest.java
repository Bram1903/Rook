/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack;

import ac.rook.core.state.TriState;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;

import static ac.rook.core.player.action.attack.AttackSession.TARGET;
import static org.assertj.core.api.Assertions.assertThat;

class AttackAllocationTest {

    private static final com.sun.management.ThreadMXBean THREADS =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static final int WARM = 5_000;
    private static final int BATCHES = 5;
    private static final int BATCH = 1_000;

    @Test
    void castsAnAttackOnAPlayerStandingStillAllocatingNothing() {
        assertThat(leastBatch(Release.V26_4, false)).isZero();
        assertThat(leastBatch(Release.V1_21_11, false)).isZero();
    }

    @Test
    void castsAnAttackOnAWalkingPlayerAllocatingNothing() {
        assertThat(leastBatch(Release.V26_4, true)).isZero();
        assertThat(leastBatch(Release.V1_21_11, true)).isZero();
    }

    // the least batch, since the thread's count takes the rest of its allocation buffer at the rare cast that refills
    // it, which is no object of the cast's
    private static long leastBatch(Release release, boolean walking) {
        AttackSession session = new AttackSession(release);
        session.addPlayer(TARGET, 2.0, 64.0, 0.0);
        session.moved(0.0, 64.0, 0.0, AttackSession.EAST);
        long[] batches = new long[BATCHES];
        for (int round = 0; round < WARM + BATCHES * BATCH; round++) {
            nextTick(session, walking, round);
            long bytes = cast(session);
            if (round >= WARM) {
                batches[(round - WARM) / BATCH] += bytes;
            }
        }
        System.out.println("An attack cast on " + release + (walking ? " walking" : " standing")
                + ", bytes in each batch of " + BATCH + ": " + Arrays.toString(batches));
        return Arrays.stream(batches).min().orElseThrow();
    }

    private static void nextTick(AttackSession session, boolean walking, int round) {
        if (walking) {
            double x = 2.0 + (round % 20) * 0.05;
            session.world().receive(session.entities().sync(TARGET, x, 64.0, 0.0));
        } else {
            session.world().receive(session.world().serverTick(() -> {}));
        }
        session.session().tickEnd();
    }

    private static long cast(AttackSession session) {
        long[] bytes = new long[1];
        TriState[] meets = new TriState[1];
        session.session().onPlayerThread(player -> {
            AttackTracker tracker = player.trackers().attack();
            long before = THREADS.getCurrentThreadAllocatedBytes();
            tracker.attack(TARGET, 0L);
            tracker.tickEnd(0);
            bytes[0] = THREADS.getCurrentThreadAllocatedBytes() - before;
            meets[0] = player.attacks().get(0).hits();
        });
        assertThat(meets[0]).isEqualTo(TriState.TRUE);
        return bytes[0];
    }
}
