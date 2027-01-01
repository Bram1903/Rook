/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.headless;

import ac.rook.protocol.user.ProtocolUser;

public interface HeadlessConnection {
    ProtocolUser user();

    void clientbound(byte[] packet, long nanos);

    void serverbound(byte[] packet, long nanos);

    void playerAvailable();

    void close();
}
