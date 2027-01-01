/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.configuration;

import ac.rook.protocol.packet.codec.PacketConstructors;
import ac.rook.protocol.packet.common.clientbound.ClientboundCustomPayload;
import ac.rook.protocol.packet.common.clientbound.StoreCookie;
import ac.rook.protocol.packet.common.clientbound.UpdateEnabledFeatures;
import ac.rook.protocol.packet.common.clientbound.UpdateTags;
import ac.rook.protocol.packet.common.clientbound.connection.ClientboundKeepAlive;
import ac.rook.protocol.packet.common.clientbound.connection.Disconnect;
import ac.rook.protocol.packet.common.clientbound.connection.Ping;
import ac.rook.protocol.packet.common.clientbound.pack.ResourcePackPop;
import ac.rook.protocol.packet.common.clientbound.pack.ResourcePackPush;
import ac.rook.protocol.packet.configuration.clientbound.ClientboundFinishConfiguration;
import ac.rook.protocol.packet.configuration.clientbound.ClientboundSelectKnownPacks;
import ac.rook.protocol.packet.configuration.clientbound.RegistryData;
import ac.rook.protocol.packet.plain.PlainClientboundPacket;

public final class ConfigurationClientboundPackets {

    public void addTo(PacketConstructors packets) {
        packets.add(Configuration.Clientbound.CLEAR_DIALOG, PlainClientboundPacket::new);
        packets.add(Configuration.Clientbound.COOKIE_REQUEST, PlainClientboundPacket::new);
        packets.add(Configuration.Clientbound.CUSTOM_PAYLOAD, ClientboundCustomPayload::new);
        packets.add(Configuration.Clientbound.CUSTOM_REPORT_DETAILS, PlainClientboundPacket::new);
        packets.add(Configuration.Clientbound.DISCONNECT, Disconnect::new);
        packets.add(Configuration.Clientbound.FINISH_CONFIGURATION, ClientboundFinishConfiguration::new);
        packets.add(Configuration.Clientbound.KEEP_ALIVE, ClientboundKeepAlive::new);
        packets.add(Configuration.Clientbound.PING, Ping::new);
        packets.add(Configuration.Clientbound.REGISTRY_DATA, RegistryData::new);
        packets.add(Configuration.Clientbound.RESOURCE_PACK_POP, ResourcePackPop::new);
        packets.add(Configuration.Clientbound.RESOURCE_PACK_PUSH, ResourcePackPush::new);
        packets.add(Configuration.Clientbound.SELECT_KNOWN_PACKS, ClientboundSelectKnownPacks::new);
        packets.add(Configuration.Clientbound.SERVER_LINKS, PlainClientboundPacket::new);
        packets.add(Configuration.Clientbound.SHOW_DIALOG, PlainClientboundPacket::new);
        packets.add(Configuration.Clientbound.COMMANDS, PlainClientboundPacket::new);
        packets.add(Configuration.Clientbound.STORE_COOKIE, StoreCookie::new);
        packets.add(Configuration.Clientbound.TRANSFER, PlainClientboundPacket::new);
        packets.add(Configuration.Clientbound.UPDATE_ENABLED_FEATURES, UpdateEnabledFeatures::new);
        packets.add(Configuration.Clientbound.UPDATE_TAGS, UpdateTags::new);
    }
}
