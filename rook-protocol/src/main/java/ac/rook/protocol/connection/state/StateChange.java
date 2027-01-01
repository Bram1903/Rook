/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state;

import ac.rook.protocol.packet.Packet;

public interface StateChange {

    void apply(Packet packet, ConnectionState state);

    // ahead of the listeners of the packet, for what they need to be there, such as the player a join brings. The
    // change itself comes after them, and not at all for a packet they cancel
    default void prepare(Packet packet, ConnectionState state) {}
}
