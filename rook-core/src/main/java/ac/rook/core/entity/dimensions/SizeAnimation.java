/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.dimensions;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import lombok.Getter;

final class SizeAnimation {

    private final int length;
    private final Transactions transactions;
    private final ClientTicks ticks;
    private final Runnable ended;
    private int starts;

    @Getter
    private boolean running;

    SizeAnimation(int length, Transactions transactions, ClientTicks ticks, Runnable ended) {
        this.length = length;
        this.transactions = transactions;
        this.ticks = ticks;
        this.ended = ended;
    }

    void start() {
        running = true;
        int start = ++starts;
        transactions.queueToPostPing(() -> endAfterTicks(start));
    }

    private void endAfterTicks(int start) {
        long firstTick = ticks.count() + 1;
        ticks.queueToTickEnd(length, () -> end(start, firstTick));
    }

    private void end(int start, long firstTick) {
        if (start != starts) {
            return;
        }
        if (!ticks.rate().regularSince(firstTick)) {
            endAfterTicks(start);
            return;
        }
        running = false;
        ended.run();
    }
}
