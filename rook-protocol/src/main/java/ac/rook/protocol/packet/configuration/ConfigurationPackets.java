/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.configuration;

import ac.rook.protocol.packet.codec.PacketConstructors;

public final class ConfigurationPackets {

    public void addTo(PacketConstructors packets) {
        new ConfigurationClientboundPackets().addTo(packets);
        new ConfigurationServerboundPackets().addTo(packets);
    }
}
