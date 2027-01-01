/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet;

import ac.rook.core.PlaySession;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DispatcherTest {

    private static final long TICK = 50_000_000L;
    private static final long SECOND = 1_000_000_000L;

    @Test
    void aThousandServerTicksSendTwoThousandPingsEachFlushedAndEachTickEndCountsOneTick() {
        PlaySession session = new PlaySession(Release.V26_4);
        RookPlayer player = session.player();
        List<String> expected = new ArrayList<>();
        for (int tick = 1; tick <= 1_000; tick++) {
            session.advanceTo(tick * TICK);
            session.serverTick();
            session.pong(-65_536 - 2 * (tick - 1));
            session.pong(-65_536 - 2 * (tick - 1) - 1);
            session.tickEnd();
            assertThat(player.ticks().count()).isEqualTo(tick);
            expected.add("ping " + (-65_536 - 2 * (tick - 1)));
            expected.add("flush");
            expected.add("server's");
            expected.add("ping " + (-65_536 - 2 * (tick - 1) - 1));
            expected.add("flush");
        }

        assertThat(session.pings()).hasSize(2_000);
        assertThat(session.toClient()).isEqualTo(expected);
    }

    @Test
    void sendsOnePingAtTheStartOfAServerTickAndOneAtItsEndEachFlushed() {
        PlaySession session = new PlaySession(Release.V26_4);
        session.serverTickStart();
        session.sendToClient();
        session.sendToClient();
        session.serverTickEnd();

        assertThat(session.toClient())
                .containsExactly("ping -65536", "flush", "server's", "server's", "ping -65537", "flush");
    }

    @Test
    void pingsThirtyTicksASecondAndNoneOfTheTicksPastThem() {
        PlaySession session = new PlaySession(Release.V26_4);
        List<Integer> ticksEachSecond = new ArrayList<>(List.of(0, 0, 0, 0, 0, 0, 0, 0, 0, 0));
        for (int tick = 0; tick < 1_000; tick++) {
            long nanos = tick * 10_000_000L;
            int before = session.pings().size();
            session.advanceTo(nanos);
            session.serverTick();
            int second = (int) (nanos / SECOND);
            ticksEachSecond.set(
                    second, ticksEachSecond.get(second) + (session.pings().size() - before) / 2);
        }

        assertThat(ticksEachSecond).containsOnly(30);
        assertThat(session.pings()).hasSize(600);
        assertThat(session.toClient()).filteredOn("flush"::equals).hasSize(600);
    }

    @Test
    void aSecondStartAndASecondEndSendNothing() {
        PlaySession session = new PlaySession(Release.V26_4);
        session.serverTickStart();
        session.serverTickStart();
        session.serverTickEnd();
        session.serverTickEnd();

        assertThat(session.toClient()).containsExactly("ping -65536", "flush", "ping -65537", "flush");
    }

    @Test
    void endsTheTickWithoutAPingWhenTheClientLeavesPlayAndSendsNothingOutsideIt() {
        PlaySession session = new PlaySession(Release.V26_4);
        session.serverTickStart();
        session.leavePlay();
        session.serverTickEnd();
        session.advanceTo(TICK);
        session.serverTick();

        assertThat(session.pings()).containsExactly(-65_536);
        assertThat(session.toClient()).filteredOn("flush"::equals).hasSize(1);
    }

    @Test
    void givesAPlayerToAJavaClientFrom1214() {
        assertThat(new PlaySession(Release.V26_4).player()).isNotNull();
        assertThat(new PlaySession(Release.V1_21_4).player()).isNotNull();
    }

    @Test
    void cancelsAPongOfRooksOwnAndPassesEveryOther() {
        PlaySession session = new PlaySession(Release.V26_4);
        session.serverTick();

        session.pong(7);
        session.pong(-65_536);
        session.pong(-65_537);
        session.pong(-65_536);
        session.pong(-65_540);

        assertThat(session.pongsToServer()).isEqualTo(3);
    }
}
