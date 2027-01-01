/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.packet.context;

import ac.rook.protocol.user.ProtocolUser;

public interface PacketContext {
    ProtocolUser user();

    Origin origin();

    long serial();

    long nanos();
}
