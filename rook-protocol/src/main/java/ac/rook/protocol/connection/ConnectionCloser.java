/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.log.LimitedLogger;
import ac.rook.protocol.log.ProtocolLog;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.user.pipeline.Position;

import java.util.logging.Level;

public final class ConnectionCloser {
    private final Connection connection;
    private final Transport transport;
    private final ConnectionEnd ending;
    private final ProtocolLog log;

    ConnectionCloser(Connection connection, Transport transport, ConnectionEnd ending, ProtocolLog log) {
        this.connection = connection;
        this.transport = transport;
        this.ending = ending;
        this.log = log;
    }

    void close(String reason) {
        Origin by = ending.endedBy();
        if (connection.end(by, reason)) {
            transport.close(by, reason);
        }
    }

    void disconnect(Text reason) {
        connection.user().execute(() -> close(Origin.ROOK, reason));
    }

    public void closeUnreadable(PacketType<?> type) {
        closeUnread("an invalid " + type.identifier());
    }

    public void closeUnread(String sent) {
        transport.drop();
        closeHostile(sent);
    }

    // for what no client sends: the player gets no message, and nothing it sent before or after goes on
    public void closeHostile(String sent) {
        if (ending.ended()) {
            return;
        }
        // a client that logged in can log in only so often, which bounds these lines of the log
        LimitedLogger lines = connection.user().loggedIn() ? log.loggedIn() : log.unreadable();
        lines.log(Level.WARNING, () -> "Closed the connection of " + connection.user() + " for sending " + sent);
        ending.closedFor(sent);
        close("Sent " + sent);
    }

    private void close(Origin by, Text reason) {
        if (ending.ended()) {
            return;
        }
        try {
            sendDisconnect(reason);
        } finally {
            if (connection.end(by, reason.plain())) {
                transport.closeFlushed(by, reason.plain());
            }
        }
    }

    private void sendDisconnect(Text reason) {
        Phase phase = connection.positions().phase(Position.SERVER, PacketFlow.CLIENTBOUND);
        Packet packet =
                new DisconnectPackets(connection.protocols().server().codecs().table()).of(phase, reason);
        if (packet != null) {
            connection.sends().sendNow(connection.writers().write(packet, Position.SERVER));
        }
    }

    public void detach() {
        transport.forward();
        ending.detach();
        connection.end(ending.endedBy(), "First packet was not a handshake");
        transport.detach();
        log.unreadable()
                .log(Level.WARNING, () -> "Skipped " + connection.user() + ", its first packet was not a handshake");
    }
}
