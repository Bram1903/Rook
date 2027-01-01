/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PendingTransactionsTest {

    private final PendingTransactions pending = new PendingTransactions();

    @Test
    void numbersEachPingSentAndReceivesThemInTheOrderSent() {
        assertThat(pending.allReceived()).isTrue();
        assertThat(pending.oldestSent()).isEqualTo(PendingTransactions.NONE);
        pending.sent(-1, false, true, 100);
        pending.sent(-2, false, true, 200);

        assertThat(pending.lastSent()).isEqualTo(2);
        assertThat(pending.oldestSent()).isEqualTo(100);
        assertThat(pending.receive(-1)).isTrue();
        assertThat(pending.lastReceived()).isEqualTo(1);
        assertThat(pending.viewSentAt()).isEqualTo(100);
        assertThat(pending.oldestSent()).isEqualTo(200);
        assertThat(pending.missedPings()).isZero();
        assertThat(pending.allReceived()).isFalse();
    }

    @Test
    void receivesEveryPingBeforeTheOneOfAPongAndCountsTheMissedOnesOfRook() {
        pending.sent(7, true, false, 100);
        pending.sent(-1, false, true, 200);
        pending.sent(8, true, false, 300);

        assertThat(pending.receive(8)).isTrue();
        assertThat(pending.lastReceived()).isEqualTo(3);
        assertThat(pending.viewSentAt()).isEqualTo(300);
        assertThat(pending.receivedExternal()).isTrue();
        assertThat(pending.missedPings()).isOne();
        assertThat(pending.allReceived()).isTrue();
    }

    @Test
    void receivesTheOldestPingOfARepeatedIdAndNoneOfAnIdNotPending() {
        pending.sent(5, true, false, 100);
        pending.sent(5, true, false, 200);

        assertThat(pending.receive(6)).isFalse();
        assertThat(pending.receive(5)).isTrue();
        assertThat(pending.viewSentAt()).isEqualTo(100);
        assertThat(pending.missedPings()).isZero();
        assertThat(pending.receive(5)).isTrue();
        assertThat(pending.viewSentAt()).isEqualTo(200);
        assertThat(pending.receive(5)).isFalse();
        assertThat(pending.lastReceived()).isEqualTo(2);
    }

    @Test
    void holdsMorePingsThanItFirstHasRoomFor() {
        for (int id = 0; id < 40; id++) {
            pending.sent(id, false, true, id);
        }
        assertThat(pending.receive(20)).isTrue();
        assertThat(pending.lastReceived()).isEqualTo(21);
        assertThat(pending.oldestSent()).isEqualTo(21);
        for (int id = 40; id < 80; id++) {
            pending.sent(id, false, true, id);
        }
        assertThat(pending.receive(79)).isTrue();
        assertThat(pending.lastReceived()).isEqualTo(80);
        assertThat(pending.allReceived()).isTrue();
    }
}
