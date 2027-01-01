/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.redaction;

import ac.rook.protocol.packet.common.clientbound.StoreCookie;
import ac.rook.protocol.packet.common.serverbound.CookieResponse;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.handshake.Handshake;
import ac.rook.protocol.packet.handshake.Intention;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.login.clientbound.CustomQuery;
import ac.rook.protocol.packet.login.serverbound.CustomQueryAnswer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.registry.Identifier;

import java.util.Map;

// the address of the player, and what proves to a proxy or a server who they are. One for each connection
final class ProxyRedaction {

    private static final byte[] NOTHING = new byte[0];
    private static final int NO_QUERY = Integer.MIN_VALUE;
    private static final Identifier VELOCITY_QUERY = new Identifier("velocity", "player_info");
    private static final String[] BEHIND_HOST = {"\0", "///"}; // BungeeCord, TCPShield

    private int velocityQuery = NO_QUERY;

    static void collect(Map<PacketType<?>, PacketChange> changes) {
        changes.put(Login.Clientbound.CUSTOM_QUERY, (proxy, packet) -> {
            proxy.customQuery(packet.read(Login.Clientbound.CUSTOM_QUERY));
            return false;
        });
        changes.put(
                Login.Serverbound.CUSTOM_QUERY_ANSWER,
                (proxy, packet) -> proxy.changed(packet.read(Login.Serverbound.CUSTOM_QUERY_ANSWER)));
        changes.put(
                Handshake.Serverbound.INTENTION,
                PacketChange.of(Handshake.Serverbound.INTENTION, ProxyRedaction::changed));
        changes.put(
                Login.Serverbound.COOKIE_RESPONSE,
                PacketChange.of(Login.Serverbound.COOKIE_RESPONSE, ProxyRedaction::changed));
        changes.put(
                Configuration.Serverbound.COOKIE_RESPONSE,
                PacketChange.of(Configuration.Serverbound.COOKIE_RESPONSE, ProxyRedaction::changed));
        changes.put(
                Configuration.Clientbound.STORE_COOKIE,
                PacketChange.of(Configuration.Clientbound.STORE_COOKIE, ProxyRedaction::changed));
        changes.put(
                Play.Serverbound.COOKIE_RESPONSE,
                PacketChange.of(Play.Serverbound.COOKIE_RESPONSE, ProxyRedaction::changed));
        changes.put(
                Play.Clientbound.STORE_COOKIE, PacketChange.of(Play.Clientbound.STORE_COOKIE, ProxyRedaction::changed));
    }

    private void customQuery(CustomQuery query) {
        if (query.channel().equals(VELOCITY_QUERY)) {
            velocityQuery = query.id();
        }
    }

    private boolean changed(CustomQueryAnswer response) {
        boolean ofVelocity = response.id() == velocityQuery;
        if (ofVelocity) {
            response.data(NOTHING);
        }
        return ofVelocity;
    }

    private static boolean changed(Intention intention) {
        String host = intention.serverAddress();
        int end = host.length();
        for (String behind : BEHIND_HOST) {
            int at = host.indexOf(behind);
            end = at >= 0 ? Math.min(end, at) : end;
        }
        if (end < host.length()) {
            intention.serverAddress(host.substring(0, end));
        }
        return end < host.length();
    }

    private static boolean changed(StoreCookie cookie) {
        cookie.payload(NOTHING);
        return true;
    }

    private static boolean changed(CookieResponse cookie) {
        cookie.payload(NOTHING);
        return true;
    }
}
