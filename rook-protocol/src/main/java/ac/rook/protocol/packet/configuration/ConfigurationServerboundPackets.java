/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.configuration;

import ac.rook.protocol.packet.codec.PacketConstructors;
import ac.rook.protocol.packet.common.serverbound.ClientInformation;
import ac.rook.protocol.packet.common.serverbound.CookieResponse;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.common.serverbound.ServerboundCustomPayload;
import ac.rook.protocol.packet.common.serverbound.ServerboundKeepAlive;
import ac.rook.protocol.packet.common.serverbound.ServerboundResourcePack;
import ac.rook.protocol.packet.configuration.serverbound.ServerboundFinishConfiguration;
import ac.rook.protocol.packet.configuration.serverbound.ServerboundSelectKnownPacks;
import ac.rook.protocol.packet.plain.PlainServerboundPacket;

public final class ConfigurationServerboundPackets {

    public void addTo(PacketConstructors packets) {
        packets.add(Configuration.Serverbound.CLIENT_INFORMATION, ClientInformation::new);
        packets.add(Configuration.Serverbound.COOKIE_RESPONSE, CookieResponse::new);
        packets.add(Configuration.Serverbound.CUSTOM_CLICK_ACTION, PlainServerboundPacket::new);
        packets.add(Configuration.Serverbound.CUSTOM_PAYLOAD, ServerboundCustomPayload::new);
        packets.add(Configuration.Serverbound.FINISH_CONFIGURATION, ServerboundFinishConfiguration::new);
        packets.add(Configuration.Serverbound.KEEP_ALIVE, ServerboundKeepAlive::new);
        packets.add(Configuration.Serverbound.PONG, Pong::new);
        packets.add(Configuration.Serverbound.RESOURCE_PACK, ServerboundResourcePack::new);
        packets.add(Configuration.Serverbound.SELECT_KNOWN_PACKS, ServerboundSelectKnownPacks::new);
    }
}
