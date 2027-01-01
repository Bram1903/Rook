/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount.state;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.TriState;

public final class DashCooldown {

    private final int ticks;
    private final Transactions transactions;
    private final ClientTicks clientTicks;
    private long maxEnd = Long.MIN_VALUE;
    private int pendingDashes;
    private boolean dashSent;

    DashCooldown(int ticks, Transactions transactions, ClientTicks clientTicks) {
        this.ticks = ticks;
        this.transactions = transactions;
        this.clientTicks = clientTicks;
    }

    public TriState isOver(long tick) {
        return pendingDashes == 0 && tick > maxEnd ? TriState.TRUE : TriState.UNKNOWN;
    }

    // whether the server may have put the mount in a dash since the last call
    public boolean takeDash() {
        boolean dashes = dashSent;
        dashSent &= pendingDashes > 0;
        return dashes;
    }

    void dashWritten(boolean dashes) {
        dashSent |= dashes;
        pendingDashes++;
        transactions.queueToPostPing(() -> {
            pendingDashes--;
            maxEnd = Math.max(maxEnd, clientTicks.count() + 1 + ticks);
        });
    }
}
