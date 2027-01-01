/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction;

import ac.rook.core.PlaySession;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionsTest {

    private final PlaySession session = new PlaySession(Release.V26_4);
    private final Transactions transactions = session.player().transactions();
    private final List<String> called = new ArrayList<>();

    @Test
    void runsTheTasksOfEachPingInTheOrderQueued() {
        session.serverTickStart();
        session.sendToClient(_ -> queue("first"));
        session.sendToClient(_ -> queue("second"));
        session.serverTickEnd();

        session.pong(-65_536);
        assertThat(called).containsExactly("first pre", "second pre");
        assertThat(transactions.pongOutOfOrder()).isFalse();
        session.pong(-65_537);
        assertThat(called).containsExactly("first pre", "second pre", "first post", "second post");
        assertThat(transactions.pongOutOfOrder()).isFalse();
    }

    @Test
    void runsTheTasksOfMissedPingsFirstInTheOrderQueuedAndFindsThePongOutOfOrder() {
        session.serverTick(_ -> queue("first"));
        session.serverTick(_ -> queue("second"));

        session.pong(-65_539);
        assertThat(called).containsExactly("first pre", "first post", "second pre", "second post");
        assertThat(transactions.pongOutOfOrder()).isTrue();

        session.pong(-65_537);
        assertThat(called).hasSize(4);
        assertThat(transactions.pongOutOfOrder()).isFalse();
    }

    @Test
    void runsATaskForThePrePingAtOnceWhereNoPingIsPending() {
        transactions.queueToPrePing(() -> called.add("at once"));
        assertThat(called).containsExactly("at once");
    }

    private void queue(String name) {
        transactions.queueToPrePing(() -> called.add(name + " pre"));
        transactions.queueToPostPing(() -> called.add(name + " post"));
    }
}
