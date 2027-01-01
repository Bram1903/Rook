/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client;

import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.network.client.ChatVisibility;
import ac.rook.protocol.packet.common.clientbound.UpdateEnabledFeatures;
import ac.rook.protocol.packet.common.serverbound.ClientInformation;
import ac.rook.protocol.packet.common.serverbound.ServerboundCustomPayload;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.registry.Identifier;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// what a client sent and was sent while it configured, for the player it becomes once it plays
public final class ConfiguredClient {

    private static final int MAX_PAYLOADS = 64;
    // one whole packet, as a client with many mods sends to register
    private static final int MAX_PAYLOAD_BYTES = 32_767;

    @Getter
    private final KnownPackRequests knownPacks = new KnownPackRequests();

    private final List<Payload> payloads = new ArrayList<>(0);
    private int payloadBytes;
    private @Nullable ChatVisibility chatVisibility;
    private @Nullable List<Identifier> enabledFeatures;
    private boolean playing;

    public void clientInformation(ClientInformation packet) {
        chatVisibility = packet.chatVisibility();
    }

    public void customPayload(ServerboundCustomPayload packet) {
        String channel = packet.channel();
        byte[] data = packet.data();
        int bytes = channel.length() + data.length;
        if (!playing && payloads.size() < MAX_PAYLOADS && payloadBytes + bytes <= MAX_PAYLOAD_BYTES) {
            payloads.add(new Payload(channel, data));
            payloadBytes += bytes;
        }
    }

    public void updateEnabledFeatures(UpdateEnabledFeatures packet, AfterContext context) {
        if (!context.cancelled()) {
            enabledFeatures = List.copyOf(packet.features());
        }
    }

    public void applyTo(RookPlayer player, RookProtocol rookProtocol) {
        playing = true;
        if (chatVisibility != null) {
            player.settings().update(chatVisibility);
        }
        if (enabledFeatures != null) {
            player.level().enabledFeatures(enabledFeatures);
        }
        for (Payload payload : payloads) {
            ServerboundCustomPayload packet = rookProtocol.packet(Configuration.Serverbound.CUSTOM_PAYLOAD);
            packet.payload(payload.channel(), payload.data());
            player.trackers().mods().customPayload(packet, rookProtocol.nanos());
        }
        payloads.clear();
    }

    private record Payload(String channel, byte[] data) {}
}
