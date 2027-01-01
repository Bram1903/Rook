/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.login;

import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.common.serverbound.CookieResponse;
import ac.rook.protocol.packet.login.clientbound.CustomQuery;
import ac.rook.protocol.packet.login.clientbound.LoginDisconnect;
import ac.rook.protocol.packet.login.clientbound.LoginFinished;
import ac.rook.protocol.packet.login.serverbound.CustomQueryAnswer;
import ac.rook.protocol.packet.login.serverbound.LoginAcknowledged;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.registry.Identifier;

import java.util.List;

public final class Login {

    private Login() {}

    public static final class Clientbound {
        public static final PacketType<ClientboundPacket> APPLY_OPTIONS = of("apply_options");
        public static final PacketType<ClientboundPacket> COOKIE_REQUEST = of("cookie_request");
        public static final PacketType<CustomQuery> CUSTOM_QUERY = of("custom_query");
        public static final PacketType<LoginDisconnect> LOGIN_DISCONNECT = of("login_disconnect");
        public static final PacketType<LoginFinished> LOGIN_FINISHED = of("login_finished");
        public static final PacketType<ClientboundPacket> SETUP_COMPRESSION = of("setup_compression");

        private static final List<PacketType<? extends ClientboundPacket>> TYPES = List.of(
                APPLY_OPTIONS, COOKIE_REQUEST, CUSTOM_QUERY, LOGIN_DISCONNECT, LOGIN_FINISHED, SETUP_COMPRESSION);

        private Clientbound() {}

        public static List<PacketType<? extends ClientboundPacket>> types() {
            return TYPES;
        }

        private static <P extends ClientboundPacket> PacketType<P> of(String name) {
            return new PacketType<>(Identifier.parse(name), Phase.LOGIN, PacketFlow.CLIENTBOUND);
        }
    }

    public static final class Serverbound {
        public static final PacketType<CookieResponse> COOKIE_RESPONSE = of("cookie_response");
        public static final PacketType<CustomQueryAnswer> CUSTOM_QUERY_ANSWER = of("custom_query_answer");
        public static final PacketType<ac.rook.protocol.packet.login.serverbound.ServerboundHello> HELLO = of("hello");
        public static final PacketType<LoginAcknowledged> LOGIN_ACKNOWLEDGED = of("login_acknowledged");

        private static final List<PacketType<? extends ServerboundPacket>> TYPES =
                List.of(COOKIE_RESPONSE, CUSTOM_QUERY_ANSWER, HELLO, LOGIN_ACKNOWLEDGED);

        private Serverbound() {}

        public static List<PacketType<? extends ServerboundPacket>> types() {
            return TYPES;
        }

        private static <P extends ServerboundPacket> PacketType<P> of(String name) {
            return new PacketType<>(Identifier.parse(name), Phase.LOGIN, PacketFlow.SERVERBOUND);
        }
    }
}
