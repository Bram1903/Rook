/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty;

import ac.rook.protocol.connection.Connections;
import ac.rook.protocol.log.LimitedLogger;
import ac.rook.protocol.netty.channel.ChannelSetup;
import ac.rook.protocol.netty.channel.InjectedChannel;
import ac.rook.protocol.netty.pipeline.snapshot.PluginClasses;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.time.TimeSource;
import ac.rook.protocol.user.pipeline.Position;
import io.netty.channel.Channel;
import io.netty.channel.EventLoop;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class ChannelInjector {
    private static final int MAX_LINES = 20;

    private final ChannelSetup setup;
    private final LimitedLogger failures;
    private final Release release;
    private final Set<InjectedChannel> injected = ConcurrentHashMap.newKeySet();
    private volatile boolean uninjected;

    public ChannelInjector(Connections connections, Release release, TimeSource time, PluginClasses plugins) {
        this.setup = new ChannelSetup(
                connections, time, plugins, new HandlerLogger(connections.log().logger()));
        this.failures = new LimitedLogger(connections.log().logger(), MAX_LINES);
        this.release = release;

        connections.addPositionListener(this::listen);
    }

    // the server's own loop goes on to its next channel or listener, which an exception thrown into it would stop
    public void tryInject(Channel channel) {
        try {
            inject(channel);
        } catch (RuntimeException thrown) {
            failed(channel, thrown);
        }
    }

    private void inject(Channel channel) {
        EventLoop thread = channel.eventLoop();
        if (thread.inEventLoop()) {
            injectNow(channel);
        } else {
            thread.execute(() -> injectNow(channel));
        }
    }

    public void uninjectAll() {
        uninjected = true;
        for (InjectedChannel channel : injected) {
            channel.uninject();
        }
    }

    private void listen(Position position) {
        if (uninjected) {
            return;
        }
        for (InjectedChannel channel : injected) {
            channel.listen(position);
        }
    }

    private void failed(Channel channel, RuntimeException thrown) {
        failures.log(Level.SEVERE, thrown, () -> "Failed to inject channel " + channel.remoteAddress());
    }

    // uninjectAll may have passed the channels between the first check and this channel's joining them
    private void injectNow(Channel channel) {
        if (uninjected) {
            return;
        }
        InjectedChannel joined = setup.inject(channel, release, injected);
        if (uninjected) {
            joined.uninject();
        }
    }
}
