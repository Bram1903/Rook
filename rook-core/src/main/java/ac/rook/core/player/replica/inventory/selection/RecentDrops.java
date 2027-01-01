/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.selection;

import ac.rook.core.player.replica.inventory.slot.Slot;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

// drops that may be from a slot the client had selected and not sent yet. MultiPlayerGameMode.tick sends it at the
// start of the next tick
final class RecentDrops {

    private long until = -1;
    private int count;

    @Getter(AccessLevel.PACKAGE)
    private boolean all;

    private @Nullable Slot slot;
    private long changes;

    void add(boolean wholeStack, long tick) {
        count = count(tick) + 1;
        all = wholeStack || count > 1 && all;
        until = tick + 1;
    }

    int count(long tick) {
        return tick <= until ? count : 0;
    }

    void from(@Nullable Slot slot) {
        this.slot = slot;
        changes = slot == null ? 0 : slot.changes();
    }

    boolean onlyChanged(Slot slot) {
        return slot == this.slot && slot.changes() == changes;
    }

    void tickEnd(long tick) {
        if (slot == null || tick <= until) {
            return;
        }
        if (onlyChanged(slot)) {
            slot.confirmTaken();
        }
        slot = null;
    }
}
