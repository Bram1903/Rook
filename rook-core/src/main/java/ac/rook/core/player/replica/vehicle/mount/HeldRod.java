/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount;

import lombok.Getter;

// which the player steers a mount with as an update of the server arrives. A mount follows that only without it
public final class HeldRod {

    private final Steering steering;
    private final Mount mount;

    @Getter
    private boolean held;

    private long slotsSent;

    public HeldRod(Steering steering, Mount mount) {
        this.steering = steering;
        this.mount = mount;
    }

    public void mayArrive(boolean ignoredBefore) {
        held = ignoredBefore && steering.certainlyHoldsRod(mount);
        slotsSent = steering.slotsSent();
    }

    public void arrived() {
        held &= steering.certainlyHoldsRod(mount);
    }

    // MultiPlayerGameMode.tick sends another slot by the tick after
    public boolean kept() {
        return held && slotsSent == steering.slotsSent();
    }
}
