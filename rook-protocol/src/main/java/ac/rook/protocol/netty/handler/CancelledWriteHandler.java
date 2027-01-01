/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.handler;

import ac.rook.protocol.netty.transport.CancelledWrite;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageEncoder;

import java.util.List;

// nearest the socket, a cancelled packet is written as nothing, so its promise completes in order with the others
public final class CancelledWriteHandler extends MessageToMessageEncoder<CancelledWrite> {

    public CancelledWriteHandler() {
        super(CancelledWrite.class);
    }

    @Override
    protected void encode(ChannelHandlerContext context, CancelledWrite cancelled, List<Object> out) {
        out.add(Unpooled.EMPTY_BUFFER);
    }
}
