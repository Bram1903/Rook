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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExternalTransactionsTest {

    private static final long TICK = 50_000_000L;
    private static final int HEAD = 1;
    private static final int TAIL = 2;

    private final PlaySession session = new PlaySession(Release.V26_4);
    private final Transactions transactions = session.player().transactions();
    private final List<String> called = new ArrayList<>();
    private int tick;

    @Test
    void runsATaskAtAnExternalPongAsAtRooksOwnInTheOrderQueued() {
        session.serverTickStart();
        session.externalPing(7);
        session.sendToClient(_ -> queue("first"));
        session.sendToClient(_ -> queue("second"));
        session.serverTickEnd();

        session.pong(-65_536);
        assertThat(called).isEmpty();
        assertThat(transactions.pongOutOfOrder()).isFalse();
        session.pong(7);
        assertThat(called).containsExactly("first pre", "second pre");
        assertThat(transactions.pongOutOfOrder()).isFalse();
        session.pong(-65_537);
        assertThat(called).containsExactly("first pre", "second pre", "first post", "second post");
        assertThat(transactions.pongOutOfOrder()).isFalse();
    }

    @Test
    void receivesTwoPendingExternalPingsOfOneIdInTheOrderSent() {
        session.externalPing(5);
        session.sendToClient(_ -> queue("first"));
        session.externalPing(5);
        session.sendToClient(_ -> queue("second"));
        session.externalPing(6);

        session.pong(5);
        assertThat(called).containsExactly("first pre");
        session.pong(5);
        assertThat(called).containsExactly("first pre", "first post", "second pre");
        session.pong(6);
        assertThat(called).containsExactly("first pre", "first post", "second pre", "second post");
    }

    @Test
    void findsAPongThatSkipsRooksOwnPingOutOfOrderAndNoneThatSkipsOnlyExternalOnes() {
        session.externalPing(1);
        session.externalPing(2);
        session.pong(2);
        assertThat(transactions.pongOutOfOrder()).isFalse();

        session.serverTick();
        session.externalPing(3);
        session.pong(3);
        assertThat(transactions.pongOutOfOrder()).isTrue();
    }

    @Test
    void passesAnExternalPongUnchangedAndCancelsRooksOwn() {
        session.serverTickStart();
        session.externalPing(3);
        session.serverTickEnd();

        session.pong(-65_536);
        assertThat(session.pongsToServer()).isZero();
        byte[] external = session.pong(3);
        assertThat(session.pongsToServer()).isEqualTo(1);
        assertThat(session.lastPongToServer()).isEqualTo(external);
        session.pong(-65_537);
        assertThat(session.pongsToServer()).isEqualTo(1);
    }

    @Test
    void sendsNoPingAfterTwentyExternallyPingedTicksAndSendsAgainTheTickAfterOneIsMissed() {
        for (int tick = 0; tick < ExternalPings.SURROUNDED_TICKS; tick++) {
            externallyPingedTick();
        }
        assertThat(rooksOwnPings()).hasSize(2 * ExternalPings.SURROUNDED_TICKS);

        for (int tick = 0; tick < 10; tick++) {
            externallyPingedTick();
        }
        assertThat(transactions.surroundTick()).isTrue();
        assertThat(rooksOwnPings()).hasSize(2 * ExternalPings.SURROUNDED_TICKS);

        nextTick();
        session.externalPing(HEAD);
        session.sendToClient();
        session.serverTickEnd();
        assertThat(transactions.surroundTick()).isTrue();

        nextTick();
        assertThat(transactions.surroundTick()).isFalse();
        assertThat(session.toClient().getLast()).isEqualTo("flush");
        assertThat(rooksOwnPings()).hasSize(2 * ExternalPings.SURROUNDED_TICKS + 1);
        session.serverTickEnd();
        assertThat(rooksOwnPings()).hasSize(2 * ExternalPings.SURROUNDED_TICKS + 2);
    }

    @Test
    void turnsFalseAtTheEndOfATickWithNoExternalPingAndSendsFromTheNextStart() {
        for (int tick = 0; tick < ExternalPings.SURROUNDED_TICKS; tick++) {
            externallyPingedTick();
        }
        nextTick();
        session.sendToClient();
        session.serverTickEnd();
        assertThat(transactions.surroundTick()).isFalse();
        assertThat(rooksOwnPings()).hasSize(2 * ExternalPings.SURROUNDED_TICKS);

        nextTick();
        session.externalPing(HEAD);
        session.sendToClient();
        session.serverTickEnd();
        session.externalPing(TAIL);
        assertThat(rooksOwnPings()).hasSize(2 * ExternalPings.SURROUNDED_TICKS + 2);
    }

    @ParameterizedTest
    @CsvSource({"false, false", "false, true", "true, false", "true, true"})
    void sendsNoPingWhicheverSideOfTheStartAndEndTheExternalOnesAre(boolean aheadOfStart, boolean aheadOfEnd) {
        for (int tick = 0; tick < 2 * ExternalPings.SURROUNDED_TICKS; tick++) {
            surroundedTick(aheadOfStart, aheadOfEnd);
        }

        assertThat(transactions.surroundTick()).isTrue();
        assertThat(rooksOwnPings()).hasSizeLessThanOrEqualTo(2 * ExternalPings.SURROUNDED_TICKS + 2);
    }

    @Test
    void sendsItsOwnBesideAPluginThatPingsAmongThePacketsOfATickAndAfterIt() {
        int ticks = 2 * ExternalPings.SURROUNDED_TICKS;
        for (int tick = 0; tick < ticks; tick++) {
            nextTick();
            session.sendToClient();
            session.externalPing(HEAD);
            session.sendToClient();
            session.serverTickEnd();
            session.externalPing(TAIL);
        }

        assertThat(rooksOwnPings()).hasSize(2 * ticks);
    }

    @Test
    void sendsItsOwnBesideAPluginThatPingsOnceATick() {
        int ticks = 2 * ExternalPings.SURROUNDED_TICKS;
        for (int tick = 0; tick < ticks; tick++) {
            nextTick();
            session.sendToClient();
            session.externalPing(TAIL);
            session.serverTickEnd();
        }

        assertThat(rooksOwnPings()).hasSize(2 * ticks);
    }

    @Test
    void endsTheTickInWhichTheExternalPingsStop() {
        for (int tick = 0; tick < 2 * ExternalPings.SURROUNDED_TICKS; tick++) {
            surroundedTick(false, true);
        }
        int before = rooksOwnPings().size();

        nextTick();
        session.externalPing(HEAD);
        session.sendToClient();
        session.serverTickEnd();
        assertThat(rooksOwnPings()).hasSize(before + 1);

        nextTick();
        session.sendToClient();
        session.serverTickEnd();
        assertThat(rooksOwnPings()).hasSize(before + 3);
    }

    @Test
    void findsAPongThatSkipsAnExternalPingOutOfOrderWhileItSendsNone() {
        for (int tick = 0; tick < ExternalPings.SURROUNDED_TICKS + 1; tick++) {
            surroundedTick(false, true);
        }
        nextTick();
        session.externalPing(100);
        session.externalPing(101);
        session.pong(100);
        session.externalPing(102);
        session.externalPing(103);

        session.pong(102);

        assertThat(transactions.pongOutOfOrder()).isTrue();
    }

    private void surroundedTick(boolean aheadOfStart, boolean aheadOfEnd) {
        if (aheadOfStart) {
            session.externalPing(HEAD);
        }
        nextTick();
        if (!aheadOfStart) {
            session.externalPing(HEAD);
        }
        session.sendToClient();
        if (aheadOfEnd) {
            session.externalPing(TAIL);
        }
        session.serverTickEnd();
        if (!aheadOfEnd) {
            session.externalPing(TAIL);
        }
    }

    private void externallyPingedTick() {
        nextTick();
        session.externalPing(HEAD);
        session.sendToClient();
        session.serverTickEnd();
        session.externalPing(TAIL);
    }

    private void nextTick() {
        session.advanceTo(++tick * TICK);
        session.serverTickStart();
    }

    private List<Integer> rooksOwnPings() {
        return session.pings().stream().filter(id -> id <= -65_536).toList();
    }

    private void queue(String name) {
        transactions.queueToPrePing(() -> called.add(name + " pre"));
        transactions.queueToPostPing(() -> called.add(name + " post"));
    }
}
