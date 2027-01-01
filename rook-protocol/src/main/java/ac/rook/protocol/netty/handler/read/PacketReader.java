/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.handler.read;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.connection.serial.PacketSerials;
import ac.rook.protocol.netty.pipeline.HandlerNames;
import ac.rook.protocol.netty.pipeline.HandlerPosition;
import ac.rook.protocol.netty.pipeline.HandlerPositions;
import ac.rook.protocol.netty.transport.HandledPacket;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.pipeline.Position;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class PacketReader {
    private static final int ID_BYTES = 5;
    private static final int NO_ID = -1;
    private static final String PAPER_CONNECTION_EVENT = "io.papermc.paper.network.ConnectionEvent";

    private final Position position;
    private final Connection connection;
    private final HandlerPositions positions;
    private final ChannelReads channel;
    private final Buffer unread = Buffer.ofPackets();
    private @Nullable LoginCompression login;
    private boolean compressed;
    private boolean first = true;

    public PacketReader(Position position, Connection connection, HandlerPositions positions, ChannelReads channel) {
        this.position = position;
        this.connection = connection;
        this.positions = positions;
        this.channel = channel;
    }

    public PacketReader atClient(HandlerPositions added) {
        PacketReader reader = new PacketReader(Position.CLIENT, connection, added, channel);
        reader.login = new LoginCompression(added.pipeline(), connection);
        return reader;
    }

    public PacketReader atServer(HandlerPositions added) {
        return new PacketReader(Position.SERVER, connection, added, channel);
    }

    public Connection connection() {
        return connection;
    }

    // a channel that hands on objects in place of bytes shows it with its first message, as a local one does
    public boolean acceptsServerbound(Object message) {
        boolean firstMessage = first;
        first = false;
        if (message instanceof ByteBuf packet) {
            return accepts(PacketFlow.SERVERBOUND, packet);
        }
        if (firstMessage) {
            channel.state().ignoreLocal();
        }
        return false;
    }

    public boolean acceptsClientbound(Object message) {
        return message instanceof ByteBuf packet && accepts(PacketFlow.CLIENTBOUND, packet);
    }

    public void serverbound(ChannelHandlerContext context, ByteBuf packet, List<Object> out) {
        read(PacketFlow.SERVERBOUND, context, packet, out);
    }

    public void clientbound(ChannelHandlerContext context, ByteBuf packet, List<Object> out) {
        read(PacketFlow.CLIENTBOUND, context, packet, out);
    }

    // the server's encoder writes into whatever stands behind it, so the encoder of Rook's is put back first
    public void beforeEncoding() {
        try {
            requireThread();
            if (!channel.state().ended()) {
                positions.encoder().check();
                positions.decoder().checkServerSwap();
            }
        } catch (RuntimeException thrown) {
            channel.logger().failedRead(HandlerNames.POSITION, connection, PacketFlow.CLIENTBOUND, thrown);
        }
    }

    public void readCompleted() {
        channel.transport().readCompleted(channel.timestamp().completed());
    }

    // read in Paper 26.4: it fires an event when compression starts, on which other plugins move their handlers
    public void userEventTriggered(Object event) {
        if (event instanceof Enum<?> constant
                && constant.getDeclaringClass().getName().equals(PAPER_CONNECTION_EVENT)
                && !channel.state().ended()) {
            positions.recheck();
        }
    }

    private boolean accepts(PacketFlow flow, ByteBuf packet) {
        compressed = false;
        if (!channel.timestamp().inEventLoop()) {
            return true;
        }
        HandlerPosition stored = positions.of(flow);
        try {
            // a handler out of its position reads another's bytes, so the position is checked before the id is trusted
            if (channel.state().ended() || !stored.check()) {
                return false;
            }
            int id = id(packet);
            LoginCompression compression = login;
            compressed = compression != null && compression.compressed(flow, id, packet);
            if (compressed
                    || channel.transport().handling(position, flow)
                    || connection.shouldRead(position, flow, id)) {
                return true;
            }
            stored.onPacket();
            numberUnread(flow, packet, id);
            return false;
        } catch (RuntimeException thrown) {
            return true;
        }
    }

    // a later position may read what this one lets go on unread, so it is numbered here all the same
    private void numberUnread(PacketFlow flow, ByteBuf packet, int id) {
        PacketSerials serials = connection.serials(flow);
        if (serials.follows(position)) {
            unread.point(packet);
            serials.passedUnread(position, packet, unread, id);
        }
    }

    private void read(PacketFlow flow, ChannelHandlerContext context, ByteBuf packet, List<Object> out) {
        if (!compressed) {
            readPacket(flow, context, packet, out);
            return;
        }
        CompressedFrame frame = new CompressedFrame(packet);
        ByteBuf inside = frame.packet();
        if (inside == null) {
            readDamaged(flow, packet, out);
            return;
        }
        try {
            int from = out.size();
            readPacket(flow, context, inside, out);
            frame.replace(inside, out, from);
        } finally {
            inside.release();
        }
    }

    // a translator that takes what Rook cannot read would let a client past its login unseen
    private void readDamaged(PacketFlow flow, ByteBuf packet, List<Object> out) {
        if (flow == PacketFlow.CLIENTBOUND) {
            out.add(packet.retain());
            return;
        }
        channel.transport().start(position, flow, packet, out);
        try {
            connection.closeUnreadable(Login.Serverbound.LOGIN_ACKNOWLEDGED);
        } finally {
            channel.transport().finish();
        }
    }

    private void readPacket(PacketFlow flow, ChannelHandlerContext context, ByteBuf packet, List<Object> out) {
        HandlerPosition stored = positions.of(flow);
        boolean completed = false;
        try {
            requireThread();
            if (channel.state().ended() || !stored.checkBeforeRead() || !stored.isAt(context)) {
                out.add(packet.retain());
                return;
            }
            HandledPacket handled = channel.transport().start(position, flow, packet, out);
            try {
                long nanos = flow == PacketFlow.CLIENTBOUND
                        ? channel.timestamp().now()
                        : channel.timestamp().nanos();
                connection.reader().read(position, flow, handled.bytes(), nanos);
            } finally {
                completed = handled.completed();
                channel.transport().finish();
            }
            stored.onPacket();
            if (!completed) {
                out.add(packet.retain());
            }
            if (channel.transport().detached()) {
                channel.state().detach();
            }
        } catch (RuntimeException thrown) {
            channel.logger().failedRead(positions.of(flow).name(), connection, flow, thrown);
            if (!completed) {
                forwardOrClose(flow, packet, out);
            }
        }
    }

    private void forwardOrClose(PacketFlow flow, ByteBuf packet, List<Object> out) {
        if (packet.refCnt() > 0) {
            out.add(packet.retain());
            return;
        }
        channel.logger().closedReleased(connection, flow);
        connection.close("Exception in " + positions.of(flow).name() + " left a " + flow + " packet released");
    }

    private void requireThread() {
        if (!channel.timestamp().inEventLoop()) {
            throw new IllegalStateException(
                    "Handler called on " + Thread.currentThread().getName() + ", not the channel's event loop");
        }
    }

    private static int id(ByteBuf packet) {
        int start = packet.readerIndex();
        int end = Math.min(packet.writerIndex(), start + ID_BYTES);
        int id = 0;
        for (int index = start; index < end; index++) {
            byte next = packet.getByte(index);
            id |= (next & 0x7F) << (7 * (index - start));
            if ((next & 0x80) == 0) {
                return id;
            }
        }
        return NO_ID;
    }
}
