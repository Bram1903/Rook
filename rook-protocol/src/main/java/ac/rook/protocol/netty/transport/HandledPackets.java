/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.transport;

import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.pipeline.Position;
import io.netty.buffer.ByteBuf;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

// a packet sent toward the server can make the server write one, which reaches the encoder while one is handled
final class HandledPackets {
    private final CancelledWrite cancelled;
    private HandledPacket[] packets;
    private int depth = -1;

    HandledPackets(CancelledWrite cancelled) {
        this.cancelled = cancelled;
        this.packets = new HandledPacket[] {new HandledPacket(cancelled)};
    }

    HandledPacket push(Position position, PacketFlow flow, ByteBuf packet, List<Object> out) {
        HandledPacket outer = at(position, flow);
        depth++;
        if (depth == packets.length) {
            packets = Arrays.copyOf(packets, depth + 1);
            packets[depth] = new HandledPacket(cancelled);
        }
        HandledPacket handled = packets[depth];
        handled.start(position, flow, packet, out);
        if (outer != null) {
            handled.appendTo(outer);
        }
        return handled;
    }

    void pop() {
        packets[depth].clear();
        depth--;
    }

    @Nullable
    HandledPacket at(Position position, PacketFlow flow) {
        for (int index = 0; index <= depth; index++) {
            if (packets[index].at(position, flow)) {
                return packets[index];
            }
        }
        return null;
    }

    HandledPacket current() {
        if (depth < 0) {
            throw new IllegalStateException("No packet is being handled");
        }
        return packets[depth];
    }
}
