/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use;

import ac.rook.core.player.RookPlayer;
import lombok.Getter;

// the clicks whose correction, ServerGamePacketListenerImpl.handleContainerClick, may still be on its way
final class PendingClicks {

    private final RookPlayer player;

    @Getter
    private long clicks;

    private long handled; // by the end of the next server tick
    private long sent;
    private long received;

    PendingClicks(RookPlayer player) {
        this.player = player;
    }

    void clicked() {
        clicks++;
    }

    void serverTickEnd() {
        long corrected = handled;
        handled = clicks;
        if (corrected > sent) {
            sent = corrected;
            player.queueToPostPing(() -> received = corrected);
        }
    }

    boolean mayBeUnhandled() {
        return clicks > sent;
    }

    boolean any() {
        return clicks > received;
    }
}
