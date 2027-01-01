/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline.snapshot;

import ac.rook.protocol.netty.pipeline.HandlerNames;
import ac.rook.protocol.netty.pipeline.lookup.HandlerVisitor;
import ac.rook.protocol.netty.pipeline.lookup.PositionLookup;
import ac.rook.protocol.user.pipeline.Pipeline;
import ac.rook.protocol.user.pipeline.PipelineHandler;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandler;
import io.netty.channel.ChannelOutboundHandler;
import io.netty.channel.ChannelPipeline;

import java.util.ArrayList;
import java.util.List;

// a packet to the client passes the handlers from the tail toward the socket, so the outbound list is read backwards
final class PipelineReader implements HandlerVisitor {
    private final PluginClasses plugins;
    private final List<PipelineHandler> inbound = new ArrayList<>();
    private final List<PipelineHandler> outbound = new ArrayList<>();

    private PipelineReader(PluginClasses plugins) {
        this.plugins = plugins;
    }

    // read in netty 4.0.23, 4.1.118 and 4.2.19: a pipeline is changed holding its own lock, so this sees no half
    static Pipeline read(ChannelPipeline pipeline, PositionLookup lookup, PluginClasses plugins) {
        PipelineReader reader = new PipelineReader(plugins);
        synchronized (pipeline) {
            lookup.walk(pipeline, reader);
        }
        return new Pipeline(reader.inbound, reader.outbound.reversed());
    }

    @Override
    public void visit(ChannelHandlerContext context) {
        ChannelHandler handler = context.handler();
        Class<?> type = handler.getClass();
        PipelineHandler entry = new PipelineHandler(
                context.name(), type.getName(), plugins.plugin(type), HandlerNames.ALL.contains(context.name()));
        if (handler instanceof ChannelInboundHandler) {
            inbound.add(entry);
        }
        if (handler instanceof ChannelOutboundHandler) {
            outbound.add(entry);
        }
    }
}
