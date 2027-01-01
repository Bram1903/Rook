/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.configuration;

import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.common.clientbound.StoreCookie;
import ac.rook.protocol.packet.common.clientbound.UpdateEnabledFeatures;
import ac.rook.protocol.packet.common.clientbound.UpdateTags;
import ac.rook.protocol.packet.common.clientbound.connection.ClientboundKeepAlive;
import ac.rook.protocol.packet.common.clientbound.connection.Disconnect;
import ac.rook.protocol.packet.common.clientbound.connection.Ping;
import ac.rook.protocol.packet.common.clientbound.pack.ResourcePackPop;
import ac.rook.protocol.packet.common.clientbound.pack.ResourcePackPush;
import ac.rook.protocol.packet.common.serverbound.ClientInformation;
import ac.rook.protocol.packet.common.serverbound.CookieResponse;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.common.serverbound.ServerboundResourcePack;
import ac.rook.protocol.packet.configuration.clientbound.ClientboundFinishConfiguration;
import ac.rook.protocol.packet.configuration.clientbound.ClientboundSelectKnownPacks;
import ac.rook.protocol.packet.configuration.clientbound.RegistryData;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.registry.Identifier;

import java.util.List;

public final class Configuration {

    private Configuration() {}

    public static final class Clientbound {
        public static final PacketType<ClientboundPacket> CLEAR_DIALOG = of("clear_dialog");
        public static final PacketType<ClientboundPacket> COMMANDS = of("commands");
        public static final PacketType<ClientboundPacket> COOKIE_REQUEST = of("cookie_request");
        public static final PacketType<ac.rook.protocol.packet.common.clientbound.ClientboundCustomPayload>
                CUSTOM_PAYLOAD = of("custom_payload");
        public static final PacketType<ClientboundPacket> CUSTOM_REPORT_DETAILS = of("custom_report_details");
        public static final PacketType<Disconnect> DISCONNECT = of("disconnect");
        public static final PacketType<ClientboundFinishConfiguration> FINISH_CONFIGURATION =
                of("finish_configuration");
        public static final PacketType<ClientboundKeepAlive> KEEP_ALIVE = of("keep_alive");
        public static final PacketType<Ping> PING = of("ping");
        public static final PacketType<RegistryData> REGISTRY_DATA = of("registry_data");
        public static final PacketType<ResourcePackPop> RESOURCE_PACK_POP = of("resource_pack_pop");
        public static final PacketType<ResourcePackPush> RESOURCE_PACK_PUSH = of("resource_pack_push");
        public static final PacketType<ClientboundSelectKnownPacks> SELECT_KNOWN_PACKS = of("select_known_packs");
        public static final PacketType<ClientboundPacket> SERVER_LINKS = of("server_links");
        public static final PacketType<ClientboundPacket> SHOW_DIALOG = of("show_dialog");
        public static final PacketType<StoreCookie> STORE_COOKIE = of("store_cookie");
        public static final PacketType<ClientboundPacket> TRANSFER = of("transfer");
        public static final PacketType<UpdateEnabledFeatures> UPDATE_ENABLED_FEATURES = of("update_enabled_features");
        public static final PacketType<UpdateTags> UPDATE_TAGS = of("update_tags");

        private static final List<PacketType<? extends ClientboundPacket>> TYPES = List.of(
                CLEAR_DIALOG,
                COMMANDS,
                COOKIE_REQUEST,
                CUSTOM_PAYLOAD,
                CUSTOM_REPORT_DETAILS,
                DISCONNECT,
                FINISH_CONFIGURATION,
                KEEP_ALIVE,
                PING,
                REGISTRY_DATA,
                RESOURCE_PACK_POP,
                RESOURCE_PACK_PUSH,
                SELECT_KNOWN_PACKS,
                SERVER_LINKS,
                SHOW_DIALOG,
                STORE_COOKIE,
                TRANSFER,
                UPDATE_ENABLED_FEATURES,
                UPDATE_TAGS);

        private Clientbound() {}

        public static List<PacketType<? extends ClientboundPacket>> types() {
            return TYPES;
        }

        private static <P extends ClientboundPacket> PacketType<P> of(String name) {
            return new PacketType<>(Identifier.parse(name), Phase.CONFIGURATION, PacketFlow.CLIENTBOUND);
        }
    }

    public static final class Serverbound {
        public static final PacketType<ClientInformation> CLIENT_INFORMATION = of("client_information");
        public static final PacketType<CookieResponse> COOKIE_RESPONSE = of("cookie_response");
        public static final PacketType<ServerboundPacket> CUSTOM_CLICK_ACTION = of("custom_click_action");
        public static final PacketType<ac.rook.protocol.packet.common.serverbound.ServerboundCustomPayload>
                CUSTOM_PAYLOAD = of("custom_payload");
        public static final PacketType<ac.rook.protocol.packet.configuration.serverbound.ServerboundFinishConfiguration>
                FINISH_CONFIGURATION = of("finish_configuration");
        public static final PacketType<ac.rook.protocol.packet.common.serverbound.ServerboundKeepAlive> KEEP_ALIVE =
                of("keep_alive");
        public static final PacketType<Pong> PONG = of("pong");
        public static final PacketType<ServerboundResourcePack> RESOURCE_PACK = of("resource_pack");
        public static final PacketType<ac.rook.protocol.packet.configuration.serverbound.ServerboundSelectKnownPacks>
                SELECT_KNOWN_PACKS = of("select_known_packs");

        private static final List<PacketType<? extends ServerboundPacket>> TYPES = List.of(
                CLIENT_INFORMATION,
                COOKIE_RESPONSE,
                CUSTOM_CLICK_ACTION,
                CUSTOM_PAYLOAD,
                FINISH_CONFIGURATION,
                KEEP_ALIVE,
                PONG,
                RESOURCE_PACK,
                SELECT_KNOWN_PACKS);

        private Serverbound() {}

        public static List<PacketType<? extends ServerboundPacket>> types() {
            return TYPES;
        }

        private static <P extends ServerboundPacket> PacketType<P> of(String name) {
            return new PacketType<>(Identifier.parse(name), Phase.CONFIGURATION, PacketFlow.SERVERBOUND);
        }
    }
}
