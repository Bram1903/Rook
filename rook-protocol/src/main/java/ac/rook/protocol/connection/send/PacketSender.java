/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.send;

import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.packet.SentPacket;
import ac.rook.protocol.connection.path.Forwarder;
import ac.rook.protocol.connection.path.PacketPath;
import ac.rook.protocol.connection.position.ConnectionPositions;
import ac.rook.protocol.connection.position.ReadPosition;
import ac.rook.protocol.connection.serial.ConnectionSerials;
import ac.rook.protocol.event.table.PacketRows;
import ac.rook.protocol.packet.table.PacketTables;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.user.pipeline.Position;

public final class PacketSender {
    private final ConnectionPositions positions;
    private final ConnectionSerials serials;
    private final PacketPath path;
    private final Forwarder forwarder;

    public PacketSender(
            ConnectionPositions positions, ConnectionSerials serials, PacketPath path, Forwarder forwarder) {
        this.positions = positions;
        this.serials = serials;
        this.path = path;
        this.forwarder = forwarder;
    }

    boolean stopped() {
        return forwarder.stopped();
    }

    boolean accepts(SentPacket sent) {
        return phase(sent) == sent.type().phase();
    }

    Phase phase(SentPacket sent) {
        return positions.phase(positions.entry(sent.position()), sent.type().flow());
    }

    void send(SentPacket sent, long nanos) {
        Position entry = positions.entry(sent.position());
        PacketFlow flow = sent.type().flow();
        CurrentPacket packet = path.next().point(flow, sent.bytes(), nanos);
        packet.number(serials.of(flow).next(), sent.origin(), sent);
        packet.type(sent.type(), PacketTables.index(sent.type()));
        ReadPosition at = positions.entered(entry, flow);
        PacketRows rows = at == null ? null : positions.rows(at);
        if (at != null && rows != null) {
            path.run(at, positions.identify(at, rows, packet), packet);
        }
        forwarder.send(entry, packet);
    }
}
