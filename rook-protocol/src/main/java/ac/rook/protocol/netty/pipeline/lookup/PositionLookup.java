/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline.lookup;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import org.jspecify.annotations.Nullable;

public interface PositionLookup {

    void walk(ChannelPipeline pipeline, HandlerVisitor visitor);

    boolean unchanged(ChannelHandlerContext own, ChannelHandlerContext server);

    void update(ChannelHandlerContext own, ChannelHandlerContext server);

    @Nullable
    ChannelHandlerContext replacement(ChannelHandlerContext removed);

    @Nullable
    ChannelHandlerContext before(ChannelHandlerContext context);

    void onPacket();

    boolean exact();

    void beforeRead();
}
