/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.serial;

import ac.rook.protocol.connection.Transport;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.pipeline.Position;

public final class ConnectionSerials {
    private final PacketSerials serverbound;
    private final PacketSerials clientbound;

    public ConnectionSerials(Transport transport) {
        this.serverbound = new PacketSerials(PacketFlow.SERVERBOUND, transport);
        this.clientbound = new PacketSerials(PacketFlow.CLIENTBOUND, transport);
    }

    public PacketSerials of(PacketFlow flow) {
        return flow == PacketFlow.SERVERBOUND ? serverbound : clientbound;
    }

    public void follow(Position position) {
        serverbound.follow(position);
        clientbound.follow(position);
    }
}
