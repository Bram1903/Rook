/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.type;

import ac.rook.protocol.packet.Packet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public interface PacketTypes<P extends Packet> {

    @SafeVarargs
    @SuppressWarnings("varargs")
    static <P extends Packet> PacketTypes<P> of(PacketTypes<? extends P>... types) {
        List<PacketType<? extends P>> together = new ArrayList<>();
        for (PacketTypes<? extends P> group : types) {
            together.addAll(group.types());
        }
        return new SeveralPacketTypes<>(together);
    }

    static <P extends Packet> PacketTypes<P> of(Collection<? extends PacketType<? extends P>> types) {
        return new SeveralPacketTypes<>(types);
    }

    List<PacketType<? extends P>> types();

    default boolean contains(PacketType<?> type) {
        return types().contains(type);
    }
}
