/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel;

import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.player.RookPlayer;

// sends the inventory again to a client that shows other items than the server has
public final class InventoryResync {

    private final RookPlayer player;
    private final MitigationActions actions;
    private final InventoryPace pace = new InventoryPace();
    private boolean requested;
    private boolean pending;
    private boolean needed;

    InventoryResync(RookPlayer player, MitigationActions actions) {
        this.player = player;
        this.actions = actions;
    }

    // a client not yet past the last one gets its next at that ping, so one at a time waits for it
    public void request() {
        if (requested) {
            return;
        }
        requested = true;
        needed = true;
        sendNeeded();
    }

    public boolean missing() {
        return needed || pending;
    }

    private void sendNeeded() {
        if (needed && !pending && pace.take()) {
            needed = false;
            pending = true;
            actions.resyncInventory(player.user());
            player.transactions().queueToPostPing(this::received);
        }
    }

    private void received() {
        pending = false;
        sendNeeded();
    }

    // a client that ends no tick still needs the inventory of what is cancelled later
    void serverTickStart(long nanos) {
        pace.serverTickStart(nanos);
        requested = false;
        sendNeeded();
    }

    void tickEnd() {
        requested = false;
    }
}
