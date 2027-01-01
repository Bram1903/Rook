/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.packet.context;

import ac.rook.protocol.event.packet.Hold;
import ac.rook.protocol.packet.ClientboundPacket;

public interface ListenContext extends PacketContext {

    void cancel();

    Hold hold();

    // right ahead of this packet from this position on, as one of whoever sent it
    void sendAhead(ClientboundPacket packet);

    void sendBehind(ClientboundPacket packet);
}
