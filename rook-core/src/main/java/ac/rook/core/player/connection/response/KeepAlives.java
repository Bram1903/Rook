/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.response;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.common.clientbound.connection.ClientboundKeepAlive;
import lombok.Getter;

import java.util.ArrayDeque;
import java.util.Deque;

// ClientCommonPacketListenerImpl.handleKeepAlive responses as it arrives, or in the next tick after a frozen window
public final class KeepAlives {

    private static final long NOT_DUE = Long.MAX_VALUE;

    private final Transactions transactions;
    private final ClientTicks ticks;
    private final Deque<Pending> pending = new ArrayDeque<>();

    @Getter
    private boolean lastLate;

    public KeepAlives(Transactions transactions, ClientTicks ticks) {
        this.transactions = transactions;
        this.ticks = ticks;
    }

    public void sent(ClientboundKeepAlive packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        Pending keepAlive = new Pending(packet.id());
        pending.add(keepAlive);
        transactions.queueToPostPing(() -> keepAlive.receivedIn = ticks.count());
    }

    public void received(long id) {
        lastLate = false;
        while (pending.stream().anyMatch(keepAlive -> keepAlive.id == id)) {
            Pending oldest = pending.remove();
            if (oldest.id == id) {
                lastLate = oldest.receivedIn < ticks.count();
                return;
            }
        }
    }

    public void login(AfterContext context) {
        if (!context.cancelled()) {
            pending.clear();
        }
    }

    private static final class Pending {

        private final long id;
        private long receivedIn = NOT_DUE;

        private Pending(long id) {
            this.id = id;
        }
    }
}
