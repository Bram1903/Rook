/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.login;

import ac.rook.protocol.packet.codec.PacketConstructors;
import ac.rook.protocol.packet.common.serverbound.CookieResponse;
import ac.rook.protocol.packet.login.serverbound.CustomQueryAnswer;
import ac.rook.protocol.packet.login.serverbound.LoginAcknowledged;
import ac.rook.protocol.packet.login.serverbound.ServerboundHello;

public final class LoginServerboundPackets {

    public void addTo(PacketConstructors packets) {
        packets.add(Login.Serverbound.COOKIE_RESPONSE, CookieResponse::new);
        packets.add(Login.Serverbound.CUSTOM_QUERY_ANSWER, CustomQueryAnswer::new);
        packets.add(Login.Serverbound.HELLO, ServerboundHello::new);
        packets.add(Login.Serverbound.LOGIN_ACKNOWLEDGED, LoginAcknowledged::new);
    }
}
