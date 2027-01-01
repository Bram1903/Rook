/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.status;

import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.common.clientbound.connection.PongResponse;
import ac.rook.protocol.packet.common.serverbound.PingRequest;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.registry.Identifier;

import java.util.List;

public final class Status {

    private Status() {}

    public static final class Clientbound {
        public static final PacketType<PongResponse> PONG_RESPONSE = of("pong_response");

        private static final List<PacketType<? extends ClientboundPacket>> TYPES = List.of(PONG_RESPONSE);

        private Clientbound() {}

        public static List<PacketType<? extends ClientboundPacket>> types() {
            return TYPES;
        }

        private static <P extends ClientboundPacket> PacketType<P> of(String name) {
            return new PacketType<>(Identifier.parse(name), Phase.STATUS, PacketFlow.CLIENTBOUND);
        }
    }

    public static final class Serverbound {
        public static final PacketType<PingRequest> PING_REQUEST = of("ping_request");
        public static final PacketType<StatusRequest> STATUS_REQUEST = of("status_request");

        private static final List<PacketType<? extends ServerboundPacket>> TYPES =
                List.of(PING_REQUEST, STATUS_REQUEST);

        private Serverbound() {}

        public static List<PacketType<? extends ServerboundPacket>> types() {
            return TYPES;
        }

        private static <P extends ServerboundPacket> PacketType<P> of(String name) {
            return new PacketType<>(Identifier.parse(name), Phase.STATUS, PacketFlow.SERVERBOUND);
        }
    }
}
