/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.status;

import ac.rook.protocol.packet.codec.PacketConstructors;
import ac.rook.protocol.packet.common.clientbound.connection.PongResponse;
import ac.rook.protocol.packet.common.serverbound.PingRequest;

public final class StatusPackets {

    public void addTo(PacketConstructors packets) {
        packets.add(Status.Clientbound.PONG_RESPONSE, PongResponse::new);
        packets.add(Status.Serverbound.PING_REQUEST, PingRequest::new);
        packets.add(Status.Serverbound.STATUS_REQUEST, StatusRequest::new);
    }
}
