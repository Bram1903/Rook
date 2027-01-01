/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.user.pipeline;

import ac.rook.protocol.packet.type.PacketFlow;

import java.util.List;

// in the order a packet from the client passes them
public enum Position {
    CLIENT("client"),
    DEFAULT("default"),
    SERVER("server");

    private static final List<Position> TOWARD_SERVER = List.of(values());
    private static final List<Position> TOWARD_CLIENT = TOWARD_SERVER.reversed();

    private final String name;

    Position(String name) {
        this.name = name;
    }

    public static List<Position> passed(PacketFlow flow) {
        return flow == PacketFlow.SERVERBOUND ? TOWARD_SERVER : TOWARD_CLIENT;
    }

    @Override
    public String toString() {
        return name;
    }
}
