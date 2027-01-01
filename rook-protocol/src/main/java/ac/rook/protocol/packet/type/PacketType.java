/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.type;

import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.List;

public record PacketType<P extends Packet>(Identifier identifier, Phase phase, PacketFlow flow)
        implements PacketTypes<P> {

    @Override
    public boolean equals(@Nullable Object other) {
        return this == other
                || other instanceof PacketType<?>(Identifier otherId, Phase otherPhase, PacketFlow otherFlow)
                        && phase == otherPhase
                        && flow == otherFlow
                        && identifier.equals(otherId);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * identifier.hashCode() + phase.ordinal()) + flow.ordinal();
    }

    @Override
    public String toString() {
        return identifier + " (" + phase + ", " + flow + ")";
    }

    @Override
    public List<PacketType<? extends P>> types() {
        return List.of(this);
    }

    @Override
    public boolean contains(PacketType<?> type) {
        return equals(type);
    }
}
