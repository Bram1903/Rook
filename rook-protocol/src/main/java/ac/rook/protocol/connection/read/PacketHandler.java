/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.read;

import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.packet.Outcome;
import ac.rook.protocol.connection.path.Forwarder;
import ac.rook.protocol.connection.path.PacketPath;
import ac.rook.protocol.connection.position.ReadPosition;
import ac.rook.protocol.connection.send.SendQueue;
import ac.rook.protocol.connection.serial.ConnectionSerials;
import ac.rook.protocol.event.table.PacketRow;
import ac.rook.protocol.packet.type.PacketFlow;
import org.jspecify.annotations.Nullable;

public final class PacketHandler {
    private final ConnectionSerials serials;
    private final PacketPath path;
    private final Forwarder forwarder;
    private final SendQueue sends;

    public PacketHandler(ConnectionSerials serials, PacketPath path, Forwarder forwarder, SendQueue sends) {
        this.serials = serials;
        this.path = path;
        this.forwarder = forwarder;
        this.sends = sends;
    }

    CurrentPacket next() {
        return path.next();
    }

    void number(ReadPosition at, CurrentPacket packet) {
        serials.of(packet.flow()).number(at.position(), packet);
    }

    boolean handle(ReadPosition at, @Nullable PacketRow row, CurrentPacket packet) {
        PacketFlow flow = packet.flow();
        long nanos = packet.nanos();
        int mark = sends.mark();
        path.run(at, row, packet);
        if (packet.outcome() == Outcome.UNREADABLE) {
            return false;
        }
        forwarder.forward(at.position(), packet);
        sends.sendWaiting(mark, flow, nanos);
        return true;
    }

    void forwardUnread() {
        forwarder.forwardUnread();
    }

    void forward(ReadPosition at, CurrentPacket packet) {
        forwarder.forward(at.position(), packet);
    }
}
