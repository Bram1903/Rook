/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.channel;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.netty.handler.CancelledWriteHandler;
import ac.rook.protocol.netty.handler.PositionCheckHandler;
import ac.rook.protocol.netty.handler.PositionDecoder;
import ac.rook.protocol.netty.handler.PositionEncoder;
import ac.rook.protocol.netty.handler.read.ChannelState;
import ac.rook.protocol.netty.handler.read.PacketReader;
import ac.rook.protocol.netty.pipeline.HandlerNames;
import ac.rook.protocol.netty.pipeline.HandlerPositions;
import ac.rook.protocol.user.pipeline.Position;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelPipeline;
import org.jspecify.annotations.Nullable;

import java.util.Set;

public final class InjectedChannel implements ChannelFutureListener, ChannelState {
    private final Channel channel;
    private final Connection connection;
    private final ChannelHandlers handlers;
    private final Set<InjectedChannel> injected;
    private @Nullable ServerPosition server;
    private @Nullable ClientPosition client;
    private boolean ended;

    InjectedChannel(Channel channel, Connection connection, ChannelHandlers handlers, Set<InjectedChannel> injected) {
        this.channel = channel;
        this.connection = connection;
        this.handlers = handlers;
        this.injected = injected;
    }

    void inject(PacketReader reader, Set<Position> listened) {
        injected.add(this);
        channel.closeFuture().addListener(this);
        if (ended) {
            return;
        }
        ChannelPipeline pipeline = channel.pipeline();
        HandlerPositions positions = handlers.positions();
        positions.decoder().add(new PositionDecoder(reader), ChannelSetup.SERVER_DECODER, connection);
        positions.encoder().add(new PositionEncoder(reader), ChannelSetup.SERVER_ENCODER, connection);
        PositionCheckHandler checkHandler = new PositionCheckHandler(reader);
        pipeline.addAfter(ChannelSetup.SERVER_ENCODER, HandlerNames.POSITION, checkHandler);
        pipeline.addFirst(HandlerNames.CANCELLED, new CancelledWriteHandler());
        server = new ServerPosition(positions, handlers.entries(), reader, checkHandler);
        client = new ClientPosition(positions, handlers.entries(), reader, checkHandler);
        if (listened.contains(Position.SERVER)) {
            injectServer();
        }
        if (listened.contains(Position.CLIENT)) {
            injectClient();
            // a translator handed the channel after Rook adds its handlers before the first packet arrives
            channel.eventLoop().execute(this::injectClient);
        }
    }

    // a position's handlers are added between two packets, so none is half way past it with the phase it set
    public void listen(Position position) {
        switch (position) {
            case SERVER -> channel.eventLoop().execute(this::injectServer);
            case CLIENT -> channel.eventLoop().execute(this::injectClient);
            case DEFAULT -> {}
        }
    }

    private void injectClient() {
        ClientPosition client = this.client;
        if (!ended && client != null) {
            client.inject();
        }
    }

    private void injectServer() {
        ServerPosition server = this.server;
        if (!ended && server != null) {
            server.inject();
        }
    }

    @Override
    public boolean ended() {
        return ended;
    }

    // the channel's own close ends the user, so it leaves once whoever closed it and whatever stands in the pipeline
    @Override
    public void operationComplete(ChannelFuture closed) {
        ended = true;
        handlers.watch().stop();
        injected.remove(this);
        connection.close();
    }

    @Override
    public void ignoreLocal() {
        handlers.logger().ignoredLocal();
        removeHandlers();
    }

    @Override
    public void detach() {
        ended = true;
        channel.closeFuture().removeListener(this);
        injected.remove(this);
        removeHandlers();
    }

    public void uninject() {
        if (channel.eventLoop().inEventLoop()) {
            uninjectNow();
        } else {
            channel.eventLoop().execute(this::uninjectNow);
        }
    }

    private void uninjectNow() {
        removeHandlers();
        channel.closeFuture().removeListener(this);
        injected.remove(this);
        if (!ended) {
            ended = true;
            connection.close();
        }
    }

    private void removeHandlers() {
        handlers.watch().stop();
        handlers.positions().remove();
        ServerPosition server = this.server;
        this.server = null;
        if (server != null) {
            server.remove();
        }
        ClientPosition client = this.client;
        this.client = null;
        if (client != null) {
            client.remove();
        }
        remove(HandlerNames.POSITION);
        remove(HandlerNames.CANCELLED);
    }

    private void remove(String name) {
        ChannelPipeline pipeline = channel.pipeline();
        if (pipeline.context(name) != null) {
            pipeline.remove(name);
        }
    }
}
