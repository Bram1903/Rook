/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.type;

import ac.rook.protocol.packet.Packet;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

final class SeveralPacketTypes<P extends Packet> implements PacketTypes<P> {
    private final List<PacketType<? extends P>> types;

    SeveralPacketTypes(Collection<? extends PacketType<? extends P>> types) {
        this.types = List.copyOf(new LinkedHashSet<>(types));
    }

    @Override
    public List<PacketType<? extends P>> types() {
        return types;
    }

    @Override
    public String toString() {
        return types.toString();
    }
}
