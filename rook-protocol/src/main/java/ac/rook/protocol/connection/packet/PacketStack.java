/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.packet;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.time.TimeSource;

import java.util.Arrays;

public final class PacketStack {
    private final Buffer replacement;
    private final TimeSource time;
    private CurrentPacket[] packets = new CurrentPacket[0];
    private int depth;

    public PacketStack(Buffer replacement, TimeSource time) {
        this.replacement = replacement;
        this.time = time;
    }

    public CurrentPacket next() {
        if (depth == packets.length) {
            packets = Arrays.copyOf(packets, depth + 1);
            packets[depth] = new CurrentPacket(replacement);
        }
        return packets[depth];
    }

    public void enter() {
        depth++;
    }

    public void leave() {
        depth--;
    }

    public int depth() {
        return depth;
    }

    public boolean empty() {
        return depth == 0;
    }

    public CurrentPacket top() {
        if (depth == 0) {
            throw new IllegalStateException("No packet is being handled");
        }
        return packets[depth - 1];
    }

    public boolean containsClientbound() {
        for (int index = 0; index < depth; index++) {
            if (packets[index].flow() == PacketFlow.CLIENTBOUND) {
                return true;
            }
        }
        return false;
    }

    // anything done while a packet is handled has the time of that packet
    public long nanos() {
        return depth == 0 ? time.nanos() : top().nanos();
    }
}
