/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.response;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.protocol.event.packet.context.AfterContext;
import lombok.Getter;

// ClientPacketListener.handleChunkBatchFinished acknowledges each batch as it arrives, ahead of the ping behind it
public final class ChunkBatches {

    private final Transactions transactions;
    private long sent;
    private long due;
    private long acknowledged;
    private long missed;

    @Getter
    private boolean lastExpected = true;

    public ChunkBatches(Transactions transactions) {
        this.transactions = transactions;
    }

    public void finished(AfterContext context) {
        if (!context.cancelled()) {
            long batch = ++sent;
            transactions.queueToPostPing(() -> due = Math.max(due, batch));
        }
    }

    public void received() {
        lastExpected = acknowledged < sent;
        if (lastExpected) {
            acknowledged++;
        }
    }

    public boolean overdue() {
        return due > Math.max(acknowledged, missed);
    }

    public void clearOverdue() {
        missed = due;
    }

    public void login(AfterContext context) {
        if (!context.cancelled()) {
            acknowledged = sent;
        }
    }
}
