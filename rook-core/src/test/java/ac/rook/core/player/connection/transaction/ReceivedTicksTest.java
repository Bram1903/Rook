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

import static org.assertj.core.api.Assertions.assertThat;

// a pong follows the ticks the client ended before it, so what the client handled before the ping is handled by the
// tick after them
class ReceivedTicksTest {

    private final PlaySession session = new PlaySession(Release.V26_4);
    private final Transactions transactions = session.player().transactions();

    @Test
    void givesTheTickAfterThoseEndedAtEachPong() {
        session.tickEnd();
        session.tickEnd();
        session.serverTick();
        long pre = transactions.lastTransactionSent() - 1;
        assertThat(transactions.receivedTick(pre)).isEqualTo(Transactions.NOT_RECEIVED);

        session.pong(-65_536);
        assertThat(transactions.receivedTick(pre)).isEqualTo(3);
        assertThat(transactions.receivedTick(pre + 1)).isEqualTo(Transactions.NOT_RECEIVED);

        session.tickEnd();
        session.pong(-65_537);
        assertThat(transactions.receivedTick(pre + 1)).isEqualTo(4);
        assertThat(transactions.receivedTick(0)).isZero();
    }

    // a pong receives every ping before it the client missed
    @Test
    void receivesTheMissedPingsAtThePongAfterThem() {
        session.serverTick();
        long pre = transactions.lastTransactionSent() - 1;
        session.tickEnd();
        session.pong(-65_537);
        assertThat(transactions.receivedTick(pre)).isEqualTo(2);
        assertThat(transactions.receivedTick(pre + 1)).isEqualTo(2);
    }
}
