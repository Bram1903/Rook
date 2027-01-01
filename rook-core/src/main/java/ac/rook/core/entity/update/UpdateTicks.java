/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.update;

import ac.rook.core.player.connection.transaction.Transactions;

import java.util.function.LongPredicate;
import java.util.function.LongUnaryOperator;

public final class UpdateTicks {

    private final LongUnaryOperator receivedTick;
    private final LongPredicate receivedTickKnown;

    public UpdateTicks(Transactions transactions) {
        this(transactions::receivedTick, transactions::receivedTickKnown);
    }

    public UpdateTicks(LongUnaryOperator receivedTick, LongPredicate receivedTickKnown) {
        this.receivedTick = receivedTick;
        this.receivedTickKnown = receivedTickKnown;
    }

    public long earliest(EntityUpdate update) {
        boolean pingForgotten = !receivedTickKnown.test(update.ping());
        if (pingForgotten) {
            return update.tick();
        }
        return Math.max(update.tick(), receivedTick.applyAsLong(update.ping()));
    }

    public long latest(EntityUpdate update) {
        return receivedTick.applyAsLong(update.ping() + 1);
    }

    public boolean known(long tick) {
        return tick != Transactions.NOT_RECEIVED;
    }
}
