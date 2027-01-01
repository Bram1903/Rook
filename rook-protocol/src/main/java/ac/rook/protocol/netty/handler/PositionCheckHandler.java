/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.handler;

import ac.rook.protocol.netty.handler.read.PacketReader;
import ac.rook.protocol.netty.pipeline.HandlerNames;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageEncoder;

import java.util.Arrays;
import java.util.List;

// before the server encodes a packet, Rook's encoders are put back behind it, as vanilla adds compression
public final class PositionCheckHandler extends MessageToMessageEncoder<Object> {
    private PacketReader[] readers;

    public PositionCheckHandler(PacketReader reader) {
        super(Object.class);
        this.readers = new PacketReader[] {reader};
    }

    public void add(PacketReader reader) {
        PacketReader[] grown = Arrays.copyOf(readers, readers.length + 1);
        grown[readers.length] = reader;
        readers = grown;
    }

    // every message is declined, so netty writes it on itself with its promise and makes no list for it
    @Override
    public boolean acceptOutboundMessage(Object message) {
        for (PacketReader reader : readers) {
            reader.beforeEncoding();
        }
        return false;
    }

    @Override
    protected void encode(ChannelHandlerContext context, Object message, List<Object> out) {
        throw new IllegalStateException("Cannot encode in " + HandlerNames.POSITION + ", which declines every message");
    }
}
