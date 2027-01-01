/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.transport;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.pipeline.Position;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class HandledPacket {
    private final Buffer bytes = Buffer.ofPackets();
    private final CancelledWrite cancelled;
    private @Nullable List<Object> out;
    private @Nullable List<Object> target;
    private @Nullable ByteBuf packet;
    private Position position = Position.DEFAULT;
    private PacketFlow flow = PacketFlow.SERVERBOUND;
    private boolean completed;

    HandledPacket(CancelledWrite cancelled) {
        this.cancelled = cancelled;
    }

    void start(Position position, PacketFlow flow, ByteBuf packet, List<Object> out) {
        this.position = position;
        this.flow = flow;
        this.packet = packet;
        this.out = out;
        this.target = out;
        this.completed = false;
        bytes.point(packet);
    }

    void appendTo(HandledPacket outer) {
        target = outer.out();
    }

    void clear() {
        packet = null;
        out = null;
        target = null;
        bytes.point(Unpooled.EMPTY_BUFFER);
    }

    public Buffer bytes() {
        return bytes;
    }

    public boolean completed() {
        return completed;
    }

    boolean at(Position position, PacketFlow flow) {
        return this.position == position && this.flow == flow;
    }

    ByteBuf packet() {
        ByteBuf stored = packet;
        if (stored == null) {
            throw new IllegalStateException("No packet is being handled");
        }
        return stored;
    }

    // netty's encoder fails an encode that gave nothing, so one whose packet went on behind another gives a marker
    @SuppressWarnings("ReferenceEquality")
    void complete(Object forwarded) {
        add(forwarded);
        if (flow == PacketFlow.CLIENTBOUND && target != out) {
            out().add(cancelled);
        }
        completed = true;
    }

    void drop() {
        if (flow == PacketFlow.CLIENTBOUND) {
            out().add(cancelled);
        }
        completed = true;
    }

    void add(Object forwarded) {
        List<Object> list = target;
        if (list == null) {
            throw new IllegalStateException("No packet is being handled");
        }
        list.add(forwarded);
    }

    List<Object> out() {
        List<Object> list = out;
        if (list == null) {
            throw new IllegalStateException("No packet is being handled");
        }
        return list;
    }
}
