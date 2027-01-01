/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.update;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class PendingUpdates<T extends ServerUpdate> {

    private final Transactions transactions;
    private final List<T> pending = new ArrayList<>();

    @Getter
    private long sent;

    public PendingUpdates(Transactions transactions) {
        this.transactions = transactions;
    }

    public final int count() {
        return pending.size();
    }

    public final T get(int index) {
        return pending.get(index);
    }

    public final @Nullable T oldestUnconfirmed() {
        for (int index = 0; index < pending.size(); index++) {
            if (!pending.get(index).applied().isTrue()) {
                return pending.get(index);
            }
        }
        return null;
    }

    public final long pendingPing() {
        T oldest = oldestUnconfirmed();
        return oldest == null ? SplitState.CONFIRMED : oldest.ping();
    }

    public final void add(T update) {
        update.sent(++sent, transactions.lastTransactionSent() + 1, transactions.lastPingNanos());
        pending.add(update);
        transactions.queueToPrePing(() -> update.applied(TriState.UNKNOWN));
        transactions.queueToPostPing(() -> update.applied(TriState.TRUE));
    }

    public final void removeApplied() {
        while (!pending.isEmpty() && pending.getFirst().applied().isTrue()) {
            pending.removeFirst();
        }
        for (int index = 0; index < pending.size(); index++) {
            pending.get(index).includeSourcePosition();
        }
    }

    protected final void appliedThrough(int last) {
        for (int index = 0; index <= last; index++) {
            pending.get(index).applied(TriState.TRUE);
        }
    }
}
