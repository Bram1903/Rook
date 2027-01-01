/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.handler;

import ac.rook.protocol.netty.handler.read.PacketReader;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandler.Sharable;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageDecoder;

import java.util.List;

// from netty 4.1.115 a decoder that is not sharable requests a read after a decode that gave nothing, as a cancel does
@Sharable
public final class PositionDecoder extends MessageToMessageDecoder<ByteBuf> {
    private final PacketReader reader;

    public PositionDecoder(PacketReader reader) {
        super(ByteBuf.class);
        this.reader = reader;
    }

    // a message declined here netty hands to the next handler itself, with no retain and no release
    @Override
    public boolean acceptInboundMessage(Object message) {
        return reader.acceptsServerbound(message);
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext context, Object event) {
        context.fireUserEventTriggered(event);
        reader.userEventTriggered(event);
    }

    @Override
    public void channelReadComplete(ChannelHandlerContext context) throws Exception {
        reader.readCompleted();
        super.channelReadComplete(context);
    }

    @Override
    protected void decode(ChannelHandlerContext context, ByteBuf packet, List<Object> out) {
        reader.serverbound(context, packet, out);
    }
}
