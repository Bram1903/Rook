/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline.snapshot;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.netty.pipeline.lookup.PositionLookup;
import ac.rook.protocol.user.pipeline.Pipeline;
import io.netty.channel.Channel;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

// netty has no event for a changed pipeline, so it is checked every second, and only while somebody listens for it
public final class PipelineWatch {
    private static final long PERIOD_SECONDS = 1;

    private final Channel channel;
    private final PluginClasses plugins;
    private final HandlerOrder order = new HandlerOrder();
    private final Runnable checkNow = this::checkNow;
    private @Nullable Connection connection;
    private @Nullable PositionLookup lookup;
    private @Nullable ScheduledFuture<?> periodic;
    private boolean due;

    public PipelineWatch(Channel channel, PluginClasses plugins) {
        this.channel = channel;
        this.plugins = plugins;
    }

    public void bind(Connection connection, PositionLookup lookup) {
        this.connection = connection;
        this.lookup = lookup;
    }

    public Pipeline snapshot() {
        PositionLookup lookup = this.lookup;
        return lookup == null ? Pipeline.EMPTY : PipelineReader.read(channel.pipeline(), lookup, plugins);
    }

    public void start() {
        channel.eventLoop().execute(this::startNow);
    }

    public void checkSoon() {
        Connection connection = this.connection;
        if (due || connection == null || !connection.pipelineWatched()) {
            return;
        }
        due = true;
        channel.eventLoop().execute(checkNow);
    }

    public void stop() {
        ScheduledFuture<?> periodic = this.periodic;
        if (periodic != null) {
            periodic.cancel(false);
            this.periodic = null;
        }
    }

    private void startNow() {
        if (periodic != null || !channel.isOpen()) {
            return;
        }
        try {
            periodic =
                    channel.eventLoop().scheduleAtFixedRate(checkNow, PERIOD_SECONDS, PERIOD_SECONDS, TimeUnit.SECONDS);
        } catch (UnsupportedOperationException ignored) {
            // netty 4.0's embedded loop of a test schedules nothing, and every other loop does
        }
        checkNow();
    }

    private void checkNow() {
        due = false;
        Connection connection = this.connection;
        PositionLookup lookup = this.lookup;
        if (connection == null || lookup == null || !channel.isOpen() || !connection.pipelineWatched()) {
            stop();
            return;
        }
        order.start();
        lookup.walk(channel.pipeline(), order);
        if (order.finish()) {
            connection.pipelineChanged(snapshot());
        }
    }
}
