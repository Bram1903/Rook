/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.registry;

import ac.rook.protocol.connection.state.ConnectionState;
import ac.rook.protocol.connection.state.StateChange;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.configuration.clientbound.RegistryData;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.user.pipeline.Position;

public final class RegistriesChange implements StateChange {
    private static final DecodedPackets<PackedRegistry> DECODED = new DecodedPackets<>();

    private final Position position;

    public RegistriesChange(Position position) {
        this.position = position;
    }

    @Override
    public void apply(Packet packet, ConnectionState state) {
        if (!(packet instanceof RegistryData data)) {
            return;
        }
        PackedRegistry registry =
                DECODED.of(packet.values(), () -> packet.values().check() ? data.registry() : null);
        if (registry != null) {
            state.syncRegistry(position, registry);
        }
    }
}
