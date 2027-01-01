/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.redaction;

import ac.rook.protocol.packet.common.clientbound.ClientboundCustomPayload;
import ac.rook.protocol.packet.common.serverbound.ServerboundCustomPayload;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.registry.Identifier;

import java.util.Map;
import java.util.Set;

// what other plugins and mods send each other: only the channel stays, unless a client's mods are found by it or it is
// Rook's own
final class PayloadRedaction {

    private static final Set<String> NAMESPACES = Set.of(
            Identifier.DEFAULT_NAMESPACE,
            "c", // the loaders of mods, to register channels
            "rook",
            "apollo",
            "consumable_optimizer",
            "fastcrystal",
            "lunar",
            "marlowcrystal",
            "walksylib");

    private static final byte[] NOTHING = new byte[0];

    private PayloadRedaction() {}

    static void collect(Map<PacketType<?>, PacketChange> changes) {
        changes.put(
                Configuration.Serverbound.CUSTOM_PAYLOAD,
                PacketChange.of(Configuration.Serverbound.CUSTOM_PAYLOAD, PayloadRedaction::changed));
        changes.put(
                Configuration.Clientbound.CUSTOM_PAYLOAD,
                PacketChange.of(Configuration.Clientbound.CUSTOM_PAYLOAD, PayloadRedaction::changed));
        changes.put(
                Play.Serverbound.CUSTOM_PAYLOAD,
                PacketChange.of(Play.Serverbound.CUSTOM_PAYLOAD, PayloadRedaction::changed));
        changes.put(
                Play.Clientbound.CUSTOM_PAYLOAD,
                PacketChange.of(Play.Clientbound.CUSTOM_PAYLOAD, PayloadRedaction::changed));
    }

    private static boolean changed(ServerboundCustomPayload payload) {
        boolean leftOut = !recorded(payload.channel());
        if (leftOut) {
            payload.data(NOTHING);
        }
        return leftOut;
    }

    private static boolean changed(ClientboundCustomPayload payload) {
        boolean leftOut = !recorded(payload.channel());
        if (leftOut) {
            payload.data(NOTHING);
        }
        return leftOut;
    }

    private static boolean recorded(String channel) {
        int end = channel.indexOf(':');
        return NAMESPACES.contains(end >= 0 ? channel.substring(0, end) : Identifier.DEFAULT_NAMESPACE);
    }
}
