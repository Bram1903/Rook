/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client;

import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.ListenContext;

// the server sends every registry again for each response, and the client fails on the second set
public final class KnownPackRequests {

    private int pending;

    public void request(AfterContext context) {
        if (!context.cancelled()) {
            pending++;
        }
    }

    // a proxy that moves a client to another server also passes on the response to the server before it
    public void response(ListenContext context) {
        if (pending == 0) {
            context.cancel();
        } else {
            pending--;
        }
    }
}
