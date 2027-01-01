/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.transport;

import ac.rook.protocol.netty.pipeline.HandlerPosition;
import ac.rook.protocol.netty.pipeline.HandlerPositions;
import ac.rook.protocol.netty.pipeline.lookup.PositionLookup;
import ac.rook.protocol.user.pipeline.Position;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import org.jspecify.annotations.Nullable;

public final class EntryContexts {
    private final ChannelPipeline pipeline;
    private final HandlerPositions defaults;
    private @Nullable HandlerPositions server;
    private @Nullable HandlerPositions client;
    private @Nullable PositionLookup lookup;

    public EntryContexts(ChannelPipeline pipeline, HandlerPositions defaults) {
        this.pipeline = pipeline;
        this.defaults = defaults;
    }

    public void bind(PositionLookup lookup) {
        this.lookup = lookup;
    }

    public void server(@Nullable HandlerPositions added) {
        server = added;
    }

    public void client(@Nullable HandlerPositions added) {
        client = added;
    }

    public boolean translated() {
        return client != null
                || (pipeline.context(ViaVersionClient.DECODER) != null
                        && pipeline.context(ViaVersionClient.ENCODER) != null);
    }

    // what is written from here reaches the next handler toward the client first
    @Nullable
    ChannelHandlerContext encoder(Position position) {
        if (position.equals(Position.CLIENT)) {
            HandlerPositions client = this.client;
            return client != null ? own(client.encoder()) : pipeline.context(ViaVersionClient.ENCODER);
        }
        if (!position.equals(Position.SERVER)) {
            return own(defaults.encoder());
        }
        HandlerPositions server = this.server;
        if (server != null) {
            return own(server.encoder());
        }
        HandlerPosition atDefault = defaults.encoder();
        atDefault.check();
        return atDefault.server();
    }

    // what is read from here reaches the next handler toward the server first, so a codec is entered from before it
    @Nullable
    ChannelHandlerContext decoder(Position position) {
        if (position.equals(Position.CLIENT)) {
            HandlerPositions client = this.client;
            return client != null ? own(client.decoder()) : before(pipeline.context(ViaVersionClient.DECODER));
        }
        if (!position.equals(Position.SERVER)) {
            return own(defaults.decoder());
        }
        HandlerPositions server = this.server;
        if (server != null) {
            return own(server.decoder());
        }
        HandlerPosition atDefault = defaults.decoder();
        atDefault.check();
        return before(atDefault.server());
    }

    private @Nullable ChannelHandlerContext before(@Nullable ChannelHandlerContext codec) {
        PositionLookup lookup = this.lookup;
        return codec == null || lookup == null ? null : lookup.before(codec);
    }

    private static @Nullable ChannelHandlerContext own(HandlerPosition position) {
        position.check();
        return position.context();
    }
}
