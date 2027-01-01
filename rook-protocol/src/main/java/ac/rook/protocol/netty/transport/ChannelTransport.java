/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.transport;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.Transport;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.netty.HandlerLogger;
import ac.rook.protocol.netty.pipeline.snapshot.PipelineWatch;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.pipeline.Pipeline;
import ac.rook.protocol.user.pipeline.Position;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.util.ReferenceCounted;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

public final class ChannelTransport implements Transport {
    private static final ViaVersionClient VIA_VERSION = new ViaVersionClient();
    private static final GeyserChannel GEYSER = new GeyserChannel();
    private static final long REASON_SECONDS = 5;

    private final Buffer replacement = new Buffer();
    private final HandledPackets handled = new HandledPackets(new CancelledWrite());
    private final Channel channel;
    private final EntryContexts entries;
    private final PipelineWatch watch;
    private final HandlerLogger logger;
    private final Runnable flush;
    private long readNanos;
    private boolean detached;

    public ChannelTransport(Channel channel, EntryContexts entries, PipelineWatch watch, HandlerLogger logger) {
        this.channel = channel;
        this.entries = entries;
        this.watch = watch;
        this.logger = logger;
        this.flush = channel::flush;
    }

    public HandledPacket start(Position position, PacketFlow flow, ByteBuf packet, List<Object> out) {
        return handled.push(position, flow, packet, out);
    }

    public void finish() {
        handled.pop();
    }

    public void readCompleted(long nanos) {
        readNanos += nanos;
    }

    @Override
    public long readNanos() {
        return readNanos;
    }

    public boolean handling(Position position, PacketFlow flow) {
        return handled.at(position, flow) != null;
    }

    @Override
    public Buffer replacement() {
        return replacement;
    }

    @Override
    public Object arrived() {
        return handled.current().packet();
    }

    @Override
    public Object forward() {
        HandledPacket packet = handled.current();
        ByteBuf forwarded = packet.packet().retain();
        packet.complete(forwarded);
        return forwarded;
    }

    @Override
    public Object replace(int length) {
        ByteBuf forwarded = channel.alloc().buffer(length);
        replacement.writeInto(forwarded, 0, length);
        handled.current().complete(forwarded);
        return forwarded;
    }

    @Override
    public void drop() {
        handled.current().drop();
    }

    @Override
    public @Nullable Object send(Position position, CurrentPacket packet) {
        PacketFlow flow = packet.flow();
        HandledPacket there = handled.at(position, flow);
        if (there != null) {
            ByteBuf sent = copy(packet);
            there.add(sent);
            return sent;
        }
        ChannelHandlerContext from =
                flow == PacketFlow.CLIENTBOUND ? entries.encoder(position) : entries.decoder(position);
        if (from == null) {
            throw new IllegalStateException("Cannot send a packet before the handlers are injected");
        }
        ByteBuf sent = copy(packet);
        switch (flow) {
            case SERVERBOUND -> from.fireChannelRead(sent);
            case CLIENTBOUND -> from.write(sent).addListener(ChannelFutureListener.FIRE_EXCEPTION_ON_FAILURE);
        }
        return null;
    }

    private ByteBuf copy(CurrentPacket packet) {
        ByteBuf copy = channel.alloc().buffer(packet.outgoingLength());
        packet.outgoing().writeInto(copy, packet.outgoingStart(), packet.outgoingLength());
        return copy;
    }

    // netty passes on the packet in hand only after its handler returned, so a flush at once would go ahead of it
    @Override
    public void flush() {
        channel.eventLoop().execute(flush);
    }

    @Override
    public boolean writable() {
        return channel.isWritable();
    }

    @Override
    public void close(Origin by, @Nullable String reason) {
        channel.close();
    }

    // vanilla waits for its reason to be written too, which has no end for a client that stopped reading
    @Override
    public void closeFlushed(Origin by, @Nullable String reason) {
        ChannelHandlerContext first = channel.pipeline().firstContext();
        ChannelFuture written =
                first == null ? channel.newSucceededFuture() : first.writeAndFlush(Unpooled.EMPTY_BUFFER);
        written.addListener(ChannelFutureListener.CLOSE);
        channel.eventLoop().schedule(() -> channel.close(), REASON_SECONDS, TimeUnit.SECONDS);
    }

    // the handlers are taken out by the reader once the packet that detached Rook has gone on
    @Override
    public void detach() {
        detached = true;
    }

    public boolean detached() {
        return detached;
    }

    @Override
    public Executor thread() {
        return channel.eventLoop();
    }

    @Override
    public boolean onThread() {
        return channel.eventLoop().inEventLoop();
    }

    @Override
    public boolean distinct(Position position) {
        return switch (position) {
            case DEFAULT -> false;
            case SERVER -> true;
            case CLIENT -> entries.translated();
        };
    }

    @Override
    public boolean released(Object message) {
        return !(message instanceof ReferenceCounted counted) || counted.refCnt() == 0;
    }

    @Override
    public Pipeline pipeline() {
        return watch.snapshot();
    }

    @Override
    public void watchPipeline() {
        watch.start();
    }

    @Override
    public boolean bedrock() {
        return GEYSER.accepted(channel);
    }

    // a ViaVersion before 5.7.1 has no such class, and one line says so for the whole server
    @Override
    public int clientProtocol() {
        ChannelHandler decoder = channel.pipeline().get(ViaVersionClient.DECODER);
        if (decoder == null) {
            return ViaVersionClient.UNKNOWN;
        }
        try {
            return VIA_VERSION.protocol(decoder);
        } catch (LinkageError tooOld) {
            logger.viaVersionTooOld();
            return ViaVersionClient.UNKNOWN;
        }
    }
}
