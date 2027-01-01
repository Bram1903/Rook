/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.lag;

import ac.rook.plugin.staff.command.TestSender;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.channels.ClosedChannelException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class DebugLagTest {

    private final EmbeddedChannel channel = new EmbeddedChannel(new ChannelInboundHandlerAdapter());
    private final DebugLag lag = new DebugLag(_ -> channel);
    private final Player steve = TestSender.player("Steve").player();

    @BeforeEach
    void freeze() {
        channel.freezeTime();
    }

    @AfterEach
    void close() {
        channel.finishAndReleaseAll();
    }

    @Test
    void standsFirstInThePipelineAndRepliesWithTheLagSet() {
        assertThat(lag.of(steve)).isEmpty();

        set(100, 20);

        assertThat(channel.pipeline().names().getFirst()).isEqualTo(LagHandler.NAME);
        assertThat(lag.of(steve)).contains(new DebugLag.Lag(100, 20));
    }

    @Test
    void aPacketEachWayLeavesAfterHalfTheRoundTripAndNotBefore() {
        set(100, 0);

        channel.writeInbound("read");
        channel.writeOutbound("written");
        advance(49);

        assertThat(channel.inboundMessages()).isEmpty();
        assertThat(channel.outboundMessages()).isEmpty();

        advance(1);

        assertThat(channel.inboundMessages()).containsExactly("read");
        assertThat(channel.outboundMessages()).containsExactly("written");
    }

    @Test
    void jitterAddsAtRandomUpToHalfOfItEachWay() {
        set(100, 40);
        List<Integer> taken = new ArrayList<>();

        for (int now = 0; now < 300; now++) {
            if (now < 200) {
                channel.writeInbound(now);
            }
            advance(1);
            for (Integer sent; (sent = channel.readInbound()) != null; ) {
                taken.add(now + 1 - sent);
            }
        }

        assertThat(taken).hasSize(200).allSatisfy(millis -> assertThat(millis).isBetween(50, 70));
        assertThat(taken.stream().distinct().count()).isGreaterThan(1);
    }

    @Test
    void lowerLagAndOffNeverLetAPacketOvertakeTheOnesWaiting() {
        set(1000, 0);
        channel.writeInbound("first");
        channel.writeOutbound("first");
        set(20, 0);
        channel.writeInbound("second");
        channel.writeOutbound("second");
        lag.remove(steve);
        channel.runPendingTasks();
        channel.writeInbound("third");
        channel.writeOutbound("third");
        advance(499);

        assertThat(channel.inboundMessages()).isEmpty();
        assertThat(channel.outboundMessages()).isEmpty();
        assertThat(lag.of(steve)).isEmpty();

        advance(1);

        assertThat(channel.inboundMessages()).containsExactly("first", "second", "third");
        assertThat(channel.outboundMessages()).containsExactly("first", "second", "third");
        assertThat(channel.pipeline().get(LagHandler.class)).isNull();
    }

    @Test
    void aFlushWaitsBehindTheWritesAheadOfIt() {
        set(200, 0);
        channel.write("slow");
        channel.flush();
        set(20, 0);
        channel.write("fast");
        advance(10);
        channel.flush();
        advance(89);

        assertThat(channel.outboundMessages()).isEmpty();

        advance(1);

        assertThat(channel.outboundMessages()).containsExactly("slow", "fast");
    }

    @Test
    void aWritesPromiseCompletesAtTheFlushThatPassesIt() {
        set(200, 0);

        ChannelFuture written = channel.write("slow");
        assertThat(written.isDone()).isFalse();
        channel.flush();

        assertThat(written.isSuccess()).isTrue();
        assertThat(channel.outboundMessages()).isEmpty();
    }

    @Test
    void closingReleasesWhatWaitsAndWritesNothing() {
        set(100, 0);
        ByteBuf read = Unpooled.buffer().writeByte(1);
        ByteBuf written = Unpooled.buffer().writeByte(2);
        channel.writeInbound(read);
        ChannelFuture unflushed = channel.write(written);

        channel.close();
        advance(100);

        assertThat(read.refCnt()).isZero();
        assertThat(written.refCnt()).isZero();
        assertThat(unflushed.cause()).isInstanceOf(ClosedChannelException.class);
        assertThat(channel.inboundMessages()).isEmpty();
        assertThat(channel.outboundMessages()).isEmpty();
    }

    private void set(int milliseconds, int jitter) {
        lag.set(steve, new DebugLag.Lag(milliseconds, jitter));
        channel.runPendingTasks();
    }

    private void advance(long milliseconds) {
        channel.advanceTimeBy(milliseconds, TimeUnit.MILLISECONDS);
        channel.runScheduledPendingTasks();
    }
}
