/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world;

import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.user.ProtocolUser;

// a packet no plugin cancelled, which is all a tracker needs of its context, for a test that hands it a packet itself
public final class SentContext implements AfterContext {

    public static final AfterContext SENT = new SentContext();

    @Override
    public boolean cancelled() {
        return false;
    }

    @Override
    public ProtocolUser user() {
        throw new UnsupportedOperationException();
    }

    @Override
    public Origin origin() {
        throw new UnsupportedOperationException();
    }

    @Override
    public long serial() {
        return 0;
    }

    @Override
    public long nanos() {
        return 0;
    }
}
