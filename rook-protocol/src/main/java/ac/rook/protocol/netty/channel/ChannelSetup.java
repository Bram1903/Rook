/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.channel;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.connection.Connections;
import ac.rook.protocol.netty.HandlerLogger;
import ac.rook.protocol.netty.handler.read.ChannelReads;
import ac.rook.protocol.netty.handler.read.PacketReader;
import ac.rook.protocol.netty.handler.read.ReadTimestamp;
import ac.rook.protocol.netty.pipeline.HandlerPositions;
import ac.rook.protocol.netty.pipeline.PositionChecks;
import ac.rook.protocol.netty.pipeline.lookup.PositionLookup;
import ac.rook.protocol.netty.pipeline.lookup.PositionLookupFactory;
import ac.rook.protocol.netty.pipeline.rule.PositionRules;
import ac.rook.protocol.netty.pipeline.snapshot.PipelineWatch;
import ac.rook.protocol.netty.pipeline.snapshot.PluginClasses;
import ac.rook.protocol.netty.transport.ChannelTransport;
import ac.rook.protocol.netty.transport.EntryContexts;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.time.TimeSource;
import ac.rook.protocol.user.pipeline.Position;
import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

public final class ChannelSetup {
    static final String SERVER_DECODER = "decoder"; // HandlerNames.DECODER
    static final String SERVER_ENCODER = "outbound_config"; // until the handshake sets the protocol

    private final Connections connections;
    private final TimeSource time;
    private final PluginClasses plugins;
    private final HandlerLogger logger;
    private final PositionRules rules = new PositionRules();
    private final Function<Connection, PositionLookup> lookups;

    public ChannelSetup(Connections connections, TimeSource time, PluginClasses plugins, HandlerLogger logger) {
        this.connections = connections;
        this.time = time;
        this.plugins = plugins;
        this.logger = logger;
        this.lookups = new PositionLookupFactory().lookups(logger);
    }

    public InjectedChannel inject(Channel channel, Release release, Set<InjectedChannel> injected) {
        checkNames(channel);
        ChannelPipeline pipeline = channel.pipeline();
        PipelineWatch watch = new PipelineWatch(channel, plugins);
        HandlerPositions positions =
                new HandlerPositions(pipeline, rules, new PositionChecks(lookups, logger, watch::checkSoon));
        EntryContexts entries = new EntryContexts(pipeline, positions);
        ChannelTransport transport = new ChannelTransport(channel, entries, watch, logger);
        Connection connection = connections.connect(release, transport);
        PositionLookup lookup = lookups.apply(connection);
        watch.bind(connection, lookup);
        entries.bind(lookup);
        InjectedChannel created = new InjectedChannel(
                channel, connection, new ChannelHandlers(positions, entries, watch, logger), injected);
        ChannelReads reads = new ChannelReads(transport, new ReadTimestamp(time, channel.eventLoop()), created, logger);
        created.inject(new PacketReader(Position.DEFAULT, connection, positions, reads), connections.listened());
        return created;
    }

    // a channel closed before it was handed in has had its handlers taken out, and is only let go of
    private static void checkNames(Channel channel) {
        for (String name : List.of(SERVER_DECODER, SERVER_ENCODER)) {
            if (channel.isOpen() && channel.pipeline().get(name) == null) {
                throw new IllegalArgumentException("No handler named " + name + " in the pipeline");
            }
        }
    }
}
