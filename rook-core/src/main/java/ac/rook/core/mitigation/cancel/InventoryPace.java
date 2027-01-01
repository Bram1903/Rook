/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel;

import java.util.concurrent.TimeUnit;

// A player whose click was cancelled sees the right items at once, a few times over. After that the inventory, which
// may be megabytes, goes out once a second by the server's clock
final class InventoryPace {

    private static final int AT_ONCE = 4;
    private static final long INTERVAL = TimeUnit.SECONDS.toNanos(1);

    private int left = AT_ONCE;
    private long countedFrom = Long.MIN_VALUE;

    boolean take() {
        if (left == 0) {
            return false;
        }
        left--;
        return true;
    }

    void serverTickStart(long nanos) {
        if (left == AT_ONCE || countedFrom == Long.MIN_VALUE) {
            countedFrom = nanos;
        } else if (nanos - countedFrom >= INTERVAL) {
            countedFrom = nanos;
            left++;
        }
    }
}
