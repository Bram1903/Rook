/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.read;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.connection.ConnectionCloser;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.position.ConnectionPositions;
import ac.rook.protocol.connection.position.ReadPosition;
import ac.rook.protocol.connection.state.ConnectionProtocols;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.table.PacketRow;
import ac.rook.protocol.event.table.PacketRows;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.user.pipeline.Position;

import java.util.Objects;

public final class PositionReader {
    private static final VarIntCodec VAR_INT = new VarIntCodec();

    private final ConnectionPositions positions;
    private final ConnectionProtocols protocols;
    private final PacketHandler handler;
    private final ConnectionCloser closer;
    private final ItemLimit items;

    public PositionReader(
            ConnectionPositions positions,
            ConnectionProtocols protocols,
            PacketHandler handler,
            ConnectionCloser closer,
            ItemLimit items) {
        this.positions = positions;
        this.protocols = protocols;
        this.handler = handler;
        this.closer = closer;
        this.items = items;
    }

    void read(Position position, PacketFlow flow, Buffer bytes, long nanos) {
        ReadPosition at = positions.at(position);
        if (at == null) {
            handler.forwardUnread();
            return;
        }
        CurrentPacket packet = handler.next().point(flow, bytes, nanos);
        switch (position) {
            case DEFAULT -> {
                if (handshake(at, packet)) {
                    readHandshake(at, packet);
                } else {
                    readPacket(at, packet);
                }
            }
            case SERVER -> readPacket(at, packet);
            case CLIENT -> readClient(at, packet);
        }
    }

    private static boolean handshake(ReadPosition at, CurrentPacket packet) {
        return packet.flow() == PacketFlow.SERVERBOUND && at.phases().phase(PacketFlow.SERVERBOUND) == Phase.HANDSHAKE;
    }

    // a connection open before Rook started shows it here, as its first packet is no handshake
    private void readHandshake(ReadPosition at, CurrentPacket packet) {
        handler.number(at, packet);
        PacketRow row = packet.identified() ? positions.identify(at, rows(at), packet) : null;
        if (row == null || !handler.handle(at, row, packet)) {
            closer.detach();
        }
    }

    // bytes with no whole id go on as they are, which the server rejects as vanilla does
    private void readPacket(ReadPosition at, CurrentPacket packet) {
        if (packet.identified()) {
            handler.number(at, packet);
            handle(at, rows(at), packet);
        } else {
            handler.forwardUnread();
        }
    }

    private PacketRows rows(ReadPosition at) {
        return Objects.requireNonNull(positions.rows(at));
    }

    // a packet that cannot be read here goes on numbered, so what the translator makes of it has its number
    private void readClient(ReadPosition at, CurrentPacket packet) {
        readClientProtocol(at, packet);
        handler.number(at, packet);
        PacketRows rows = positions.rows(at);
        if (rows == null || !packet.identified()) {
            handler.forward(at, packet);
        } else {
            handle(at, rows, packet);
        }
    }

    private void handle(ReadPosition at, PacketRows rows, CurrentPacket packet) {
        PacketRow row = positions.identify(at, rows, packet);
        PacketType<?> type = packet.type();
        if (row != null && packet.origin() == Origin.CLIENT && positions.first(at) && items.exceeded(packet)) {
            closer.closeUnread("too many items");
        } else if (!handler.handle(at, row, packet)) {
            closer.closeUnreadable(Objects.requireNonNull(type));
        }
    }

    // ServerboundHandshakePacket starts with the protocol the client speaks, in every release
    private void readClientProtocol(ReadPosition at, CurrentPacket packet) {
        if (protocols.translated() || !packet.identified() || !handshake(at, packet)) {
            return;
        }
        int start = packet.fieldsStart();
        if (VAR_INT.skip(packet.bytes(), start, packet.end()) >= 0) {
            Protocol client = Protocol.of((int) VAR_INT.decode(packet.bytes(), start));
            if (client.supported()) {
                protocols.client(client);
            }
        }
    }
}
