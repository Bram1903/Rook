/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.login;

import ac.rook.protocol.packet.codec.PacketConstructors;
import ac.rook.protocol.packet.login.clientbound.CustomQuery;
import ac.rook.protocol.packet.login.clientbound.LoginDisconnect;
import ac.rook.protocol.packet.login.clientbound.LoginFinished;
import ac.rook.protocol.packet.plain.PlainClientboundPacket;

public final class LoginClientboundPackets {

    public void addTo(PacketConstructors packets) {
        packets.add(Login.Clientbound.APPLY_OPTIONS, PlainClientboundPacket::new);
        packets.add(Login.Clientbound.COOKIE_REQUEST, PlainClientboundPacket::new);
        packets.add(Login.Clientbound.CUSTOM_QUERY, CustomQuery::new);
        packets.add(Login.Clientbound.LOGIN_DISCONNECT, LoginDisconnect::new);
        packets.add(Login.Clientbound.LOGIN_FINISHED, LoginFinished::new);
        packets.add(Login.Clientbound.SETUP_COMPRESSION, PlainClientboundPacket::new);
    }
}
