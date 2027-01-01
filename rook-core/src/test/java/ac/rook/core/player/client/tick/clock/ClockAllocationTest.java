/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.clock;

import ac.rook.core.PlaySession;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.state.ClientTickEnd;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.assertj.core.api.Assertions.assertThat;

class ClockAllocationTest {

    private static final long INTERVAL = 50_000_000L;
    private static final int TICKS = 1_000;

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    @Test
    void aPongAndATickEndThatFlagNothingAllocateNothing() {
        PlaySession session = new PlaySession(Release.V26_4);
        RookPlayer player = session.player();
        Pong pong = session.packet(Play.Serverbound.PONG);
        ClientTickEnd tickEnd = session.packet(Play.Serverbound.CLIENT_TICK_END);
        long nanos = 0;
        for (int tick = 0; tick < 100_000; tick++) {
            nanos = ticked(player, pong, tickEnd, nanos);
        }
        long least = Long.MAX_VALUE;
        for (int batch = 0; batch < 10; batch++) {
            long before = threads.getCurrentThreadAllocatedBytes();
            for (int tick = 0; tick < TICKS; tick++) {
                nanos = ticked(player, pong, tickEnd, nanos);
            }
            least = Math.min(least, threads.getCurrentThreadAllocatedBytes() - before);
        }
        assertThat(player.ticks().clock().fastClock()).isNull();
        assertThat(least).isZero();
    }

    private static long ticked(RookPlayer player, Pong pong, ClientTickEnd tickEnd, long nanos) {
        long next = nanos + INTERVAL;
        player.ticks().pong(nanos, nanos + 20_000_000L);
        player.checks().packet(pong, nanos + 20_000_000L);
        player.ticks().tickEnd(nanos + 21_000_000L);
        player.checks().tickEnd(nanos + 21_000_000L);
        player.checks().packet(tickEnd, nanos + 21_000_000L);
        player.ticks().runQueued();
        return next;
    }
}
