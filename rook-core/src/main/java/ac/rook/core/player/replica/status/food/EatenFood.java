/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.food;

import ac.rook.core.player.connection.transaction.Transactions;

// FoodData.eat on the client, which raises its level until ClientPacketListener.handleSetHealth writes the server's
final class EatenFood {

    private final Transactions transactions;
    private int eaten;
    private int overwritten;

    EatenFood(Transactions transactions) {
        this.transactions = transactions;
    }

    int pending() {
        return eaten - overwritten;
    }

    void eat(int nutrition) {
        eaten += nutrition;
    }

    void overwrite() {
        Write write = new Write();
        transactions.queueToPrePing(() -> write.eatenBefore = eaten);
        transactions.queueToPostPing(() -> overwritten = Math.max(overwritten, write.eatenBefore));
    }

    private static final class Write {

        private int eatenBefore;
    }
}
