/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.path;

import ac.rook.protocol.connection.ConnectionEnd;
import ac.rook.protocol.connection.Transport;
import ac.rook.protocol.connection.hold.ConnectionHolds;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.serial.ConnectionSerials;
import ac.rook.protocol.user.pipeline.Position;

public final class Forwarder {
    private final Transport transport;
    private final ConnectionSerials serials;
    private final ConnectionHolds holds;
    private final ConnectionEnd ending;

    public Forwarder(Transport transport, ConnectionSerials serials, ConnectionHolds holds, ConnectionEnd ending) {
        this.transport = transport;
        this.serials = serials;
        this.holds = holds;
        this.ending = ending;
    }

    public boolean stopped() {
        return ending.stopped();
    }

    public void forward(Position position, CurrentPacket packet) {
        if (ending.stopped()) {
            transport.drop();
        } else if (holds.holding(position, packet.flow())) {
            transport.drop();
            holds.add(position, packet);
        } else if (packet.cancelled()) {
            transport.drop();
        } else {
            Object message = packet.changed() ? transport.replace(packet.outgoingLength()) : transport.forward();
            serials.of(packet.flow()).passed(position, packet, message);
        }
    }

    public void forwardUnread() {
        transport.forward();
    }

    public void send(Position position, CurrentPacket packet) {
        if (ending.stopped()) {
            return;
        }
        if (holds.holding(position, packet.flow())) {
            holds.add(position, packet);
        } else {
            serials.of(packet.flow()).send(position, packet);
        }
    }
}
