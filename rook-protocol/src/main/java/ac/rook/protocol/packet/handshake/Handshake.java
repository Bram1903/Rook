/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.handshake;

import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.registry.Identifier;

import java.util.List;

public final class Handshake {

    private Handshake() {}

    public static final class Serverbound {
        public static final PacketType<Intention> INTENTION = of("intention");

        private static final List<PacketType<? extends ServerboundPacket>> TYPES = List.of(INTENTION);

        private Serverbound() {}

        public static List<PacketType<? extends ServerboundPacket>> types() {
            return TYPES;
        }

        private static <P extends ServerboundPacket> PacketType<P> of(String name) {
            return new PacketType<>(Identifier.parse(name), Phase.HANDSHAKE, PacketFlow.SERVERBOUND);
        }
    }
}
