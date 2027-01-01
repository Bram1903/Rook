/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.tick;

import ac.rook.core.PlaySession;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TickTransactionsTest {

    private final PlaySession session = new PlaySession(Release.V26_4);
    private final Transactions transactions = session.player().transactions();
    private final List<String> called = new ArrayList<>();

    @Test
    void runsWhatWasQueuedPastTheRateLimitOnTheNextTickItPings() {
        for (int tick = 0; tick < TransactionRateLimiter.MAX_TICKS_PER_SECOND; tick++) {
            session.serverTick();
        }
        session.serverTick(_ -> queue("past the rate limit"));
        assertThat(session.pings()).hasSize(2 * TransactionRateLimiter.MAX_TICKS_PER_SECOND);

        session.pong(-65_536 - 2 * TransactionRateLimiter.MAX_TICKS_PER_SECOND + 1);
        assertThat(called).containsExactly("past the rate limit pre");

        session.advanceTo(1_000_000_000L);
        session.serverTickStart();
        session.pong(-65_536 - 2 * TransactionRateLimiter.MAX_TICKS_PER_SECOND);
        assertThat(called).containsExactly("past the rate limit pre", "past the rate limit post");
    }

    private void queue(String name) {
        transactions.queueToPrePing(() -> called.add(name + " pre"));
        transactions.queueToPostPing(() -> called.add(name + " post"));
    }
}
