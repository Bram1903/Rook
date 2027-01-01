/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.lag;

import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import io.netty.util.concurrent.ScheduledFuture;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.nio.channels.ClosedChannelException;
import java.util.ArrayDeque;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

final class LagHandler extends ChannelDuplexHandler {

    public static final String NAME = "rook_debug_lag";

    private static final Object FLUSH = new Object();
    private static final long POLL_NANOS = TimeUnit.MILLISECONDS.toNanos(1);

    private final WaitingPackets inbound = new WaitingPackets();
    private final WaitingPackets outbound = new WaitingPackets();
    // a socket completes the promise of a write at the next flush, and so does a write that waits here
    private final ArrayDeque<ChannelPromise> unflushed = new ArrayDeque<>();
    private final Runnable poll = this::poll;

    @Getter
    private volatile DebugLag.@Nullable Lag lag;

    private @Nullable ChannelHandlerContext context;
    private @Nullable ScheduledFuture<?> polling;
    private boolean closed;

    void lag(DebugLag.Lag lag) {
        this.lag = lag;
    }

    void off() {
        lag = null;
        leaveIfIdle();
    }

    @Override
    public void handlerAdded(ChannelHandlerContext ctx) {
        context = ctx;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object message) {
        long now = now(ctx);
        if (inbound.queue(message, due(now), now)) {
            startPolling(ctx);
        } else {
            ctx.fireChannelRead(message);
        }
    }

    @Override
    public void write(ChannelHandlerContext ctx, Object message, ChannelPromise promise) {
        long now = now(ctx);
        if (closed || !outbound.queue(message, due(now), now)) {
            ctx.write(message, promise);
            return;
        }
        unflushed.addLast(promise);
        startPolling(ctx);
    }

    @Override
    public void flush(ChannelHandlerContext ctx) {
        completeUnflushed();
        long now = now(ctx);
        if (closed || !outbound.queue(FLUSH, now, now)) {
            ctx.flush();
            return;
        }
        startPolling(ctx);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        closed = true;
        stopPolling();
        inbound.discard();
        outbound.discard();
        ClosedChannelException cause = new ClosedChannelException();
        while (!unflushed.isEmpty()) {
            unflushed.pollFirst().tryFailure(cause);
        }
        ctx.fireChannelInactive();
    }

    @Override
    public void handlerRemoved(ChannelHandlerContext ctx) {
        stopPolling();
        release(ctx, Long.MAX_VALUE);
        completeUnflushed();
    }

    private void poll() {
        ChannelHandlerContext ctx = context;
        if (ctx == null) {
            return;
        }
        release(ctx, now(ctx));
        if (inbound.isEmpty() && outbound.isEmpty()) {
            stopPolling();
            leaveIfIdle();
        }
    }

    private void release(ChannelHandlerContext ctx, long until) {
        Object message;
        while ((message = inbound.next(until)) != null) {
            ctx.fireChannelRead(message);
        }
        while ((message = outbound.next(until)) != null) {
            if (message == FLUSH) {
                ctx.flush();
            } else {
                ctx.write(message, ctx.voidPromise());
            }
        }
    }

    private void leaveIfIdle() {
        ChannelHandlerContext ctx = context;
        if (lag == null && ctx != null && !ctx.isRemoved() && inbound.isEmpty() && outbound.isEmpty()) {
            ctx.pipeline().remove(this);
        }
    }

    private long due(long now) {
        DebugLag.Lag current = lag;
        if (current == null) {
            return now;
        }
        long jitter = TimeUnit.MILLISECONDS.toNanos(current.jitter()) / 2;
        long random = jitter == 0 ? 0 : ThreadLocalRandom.current().nextLong(jitter + 1);
        return now + TimeUnit.MILLISECONDS.toNanos(current.milliseconds()) / 2 + random;
    }

    private void completeUnflushed() {
        while (!unflushed.isEmpty()) {
            unflushed.pollFirst().trySuccess();
        }
    }

    private void startPolling(ChannelHandlerContext ctx) {
        if (polling == null) {
            polling = ctx.executor().scheduleAtFixedRate(poll, POLL_NANOS, POLL_NANOS, TimeUnit.NANOSECONDS);
        }
    }

    private void stopPolling() {
        ScheduledFuture<?> running = polling;
        if (running != null) {
            running.cancel(false);
            polling = null;
        }
    }

    private static long now(ChannelHandlerContext ctx) {
        return ctx.executor().ticker().nanoTime();
    }
}
