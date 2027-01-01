/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick;

import ac.rook.core.player.client.tick.clock.ClientClock;
import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.player.connection.transaction.QueuedTasks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.protocol.event.packet.context.AfterContext;
import lombok.Getter;

public final class ClientTicks {

    private final QueuedTasks queued = new QueuedTasks();

    @Getter
    private final TickRate rate;

    @Getter
    private final ClientClock clock;

    @Getter
    private long count;

    // Minecraft.tick picks before Level.tickEntities, so the picks are checked against an entity where it was
    @Getter
    private long entityTick = 1;

    public ClientTicks(Transactions transactions) {
        this.rate = new TickRate(transactions);
        this.clock = new ClientClock(rate);
    }

    public void queueToTickEnd(int ticks, Runnable task) {
        if (ticks < 1) {
            throw new IllegalArgumentException("Ticks must be at least 1, was " + ticks);
        }
        queued.queue(count + ticks, task);
    }

    public void login(AfterContext context) {
        if (!context.cancelled()) {
            clock.login(context.nanos());
        }
    }

    public void startConfiguration(AfterContext context) {
        if (!context.cancelled()) {
            clock.startConfiguration();
        }
    }

    public void pong(long pingSent, long nanos) {
        clock.pong(pingSent, nanos);
    }

    public void tickEnd(long nanos) {
        count++;
        rate.tickEnd(count);
        clock.tickEnd(nanos);
    }

    public void entitiesTicked() {
        entityTick = count + 1;
    }

    public void runQueued() {
        queued.runReached(count);
    }
}
