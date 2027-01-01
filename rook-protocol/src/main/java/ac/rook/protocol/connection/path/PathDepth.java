/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.path;

import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.connection.hold.ConnectionHolds;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.state.ConnectionProtocols;
import ac.rook.protocol.release.ProtocolInUse;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

final class PathDepth {
    private final ConnectionUser user;
    private final ConnectionProtocols protocols;
    private final ConnectionPackets packets;
    private final ListenStageContext listen;
    private final AfterStageContext after;
    private @Nullable ConnectionPackets clientPackets;

    PathDepth(ConnectionUser user, ConnectionProtocols protocols, ConnectionHolds holds, CurrentPacket packet) {
        this.user = user;
        this.protocols = protocols;
        this.packets = new ConnectionPackets(protocols.server().codecs().table(), user);
        this.listen = new ListenStageContext(user, holds, packet);
        this.after = new AfterStageContext(user, packet);
    }

    ConnectionPackets packets(Position position) {
        ProtocolInUse client = protocols.client();
        if (position != Position.CLIENT || client == null) {
            return packets;
        }
        ConnectionPackets clientPackets = this.clientPackets;
        if (clientPackets == null) {
            clientPackets = new ConnectionPackets(client.codecs().table(), user);
            this.clientPackets = clientPackets;
        }
        return clientPackets;
    }

    ListenStageContext listen() {
        return listen;
    }

    AfterStageContext after() {
        return after;
    }
}
