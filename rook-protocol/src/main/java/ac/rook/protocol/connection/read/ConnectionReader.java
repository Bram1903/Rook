/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.read;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.ConnectionEnd;
import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.connection.Transport;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.pipeline.Position;

public final class ConnectionReader {
    private final ConnectionUser user;
    private final Transport transport;
    private final ConnectionEnd ending;
    private final PositionReader reader;
    // a packet the other side responds to inside its read is older than the response, so each flow has its own
    private final long[] lastNanos = {Long.MIN_VALUE, Long.MIN_VALUE};

    public ConnectionReader(ConnectionUser user, Transport transport, ConnectionEnd ending, PositionReader reader) {
        this.user = user;
        this.transport = transport;
        this.ending = ending;
        this.reader = reader;
    }

    public void read(Position position, PacketFlow flow, Buffer packet, long nanos) {
        if (ending.stopped()) {
            readAfterEnd();
            return;
        }
        checkTime(flow, nanos);
        Thread outer = user.thread().enter();
        try {
            reader.read(position, flow, packet, nanos);
        } finally {
            user.thread().exit(outer);
        }
    }

    private void readAfterEnd() {
        if (ending.closedByTransport()) {
            throw new IllegalStateException("Packet received for " + user + " after the connection closed");
        }
        if (ending.detached()) {
            transport.forward();
        } else {
            transport.drop();
        }
    }

    private void checkTime(PacketFlow flow, long nanos) {
        long last = lastNanos[flow.ordinal()];
        if (nanos < last) {
            throw new IllegalArgumentException("Packet of " + user + " at " + nanos
                    + " nanoseconds is earlier than the last at " + last + " nanoseconds");
        }
        lastNanos[flow.ordinal()] = nanos;
    }
}
