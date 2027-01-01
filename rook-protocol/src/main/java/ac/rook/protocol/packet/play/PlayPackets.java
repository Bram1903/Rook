/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play;

import ac.rook.protocol.packet.codec.PacketConstructors;

public final class PlayPackets {

    public void addTo(PacketConstructors packets) {
        new PlayClientboundPackets().addTo(packets);
        new PlayServerboundPackets().addTo(packets);
    }
}
