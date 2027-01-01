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
import io.netty.handler.codec.MessageToMessageEncoder;

import java.util.List;

@Sharable
public final class PositionEncoder extends MessageToMessageEncoder<ByteBuf> {
    private final PacketReader reader;

    public PositionEncoder(PacketReader reader) {
        super(ByteBuf.class);
        this.reader = reader;
    }

    // a message declined here netty writes on itself with its promise, with no list, no retain and no release
    @Override
    public boolean acceptOutboundMessage(Object message) {
        return reader.acceptsClientbound(message);
    }

    @Override
    protected void encode(ChannelHandlerContext context, ByteBuf packet, List<Object> out) {
        reader.clientbound(context, packet, out);
    }
}
