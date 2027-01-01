/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.transaction.id.PingIdSource;
import ac.rook.core.player.connection.transaction.tick.TickTransactions;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.common.clientbound.connection.Ping;
import ac.rook.protocol.packet.common.serverbound.Pong;
import lombok.Getter;

import java.util.function.LongConsumer;

// every ping to the client is a transaction, whoever sent it: the tasks queued to it run at its pong
public final class Transactions {

    public static final long NOT_RECEIVED = ReceivedTicks.NOT_RECEIVED;

    private final TickTransactions tickTransactions;
    private final BundleTransactions bundleTransactions;
    private final PendingTransactions pending = new PendingTransactions();
    private final ReceivedTicks receivedTicks = new ReceivedTicks();
    private final QueuedTasks tasks = new QueuedTasks();

    @Getter
    private final PendingReads reads = new PendingReads();

    @Getter
    private boolean pongOutOfOrder;

    @Getter
    private boolean pongNotPending;

    @Getter
    private boolean tickInBundle;

    private int missedPongs;
    private long lastBeforeHold;
    private long releasedAt = PendingTransactions.NONE;

    public Transactions(RookPlayer player, RookProtocol rookProtocol, PingIdSource pingIds) {
        this.tickTransactions = new TickTransactions(player, rookProtocol, pingIds);
        this.bundleTransactions = new BundleTransactions(rookProtocol, tickTransactions.ids(), pingIds.bundles());
    }

    // no ping is pending, so the client may apply what is sent now at any moment
    public void queueToPrePing(Runnable task) {
        if (pending.allReceived()) {
            task.run();
            return;
        }
        tasks.queue(pending.lastSent(), task);
    }

    public void queueToPostPing(Runnable task) {
        tasks.queue(pending.lastSent() + 1, task);
    }

    public <T> SplitState<T> splitState(T value) {
        return splitState(value, _ -> {});
    }

    public <T> SplitState<T> splitState(T value, LongConsumer confirmed) {
        return new SplitState<>(this, value, confirmed);
    }

    public void serverTickStart(long nanos) {
        bundleTransactions.serverTickStart();
        tickTransactions.serverTickStart(nanos);
    }

    public void serverTickEnd(long nanos) {
        tickTransactions.serverTickEnd(nanos);
    }

    // with pings of its own around the packet in hand, so the tick it is applied in is known
    public void surround(ListenContext context) {
        if (tickTransactions.joined()) {
            bundleTransactions.surround(context);
        }
    }

    public void login(AfterContext context) {
        tickTransactions.login(context);
    }

    public void startConfiguration(AfterContext context) {
        tickTransactions.startConfiguration(context);
    }

    // a plugin's own sends reach the after stage only, which also has whether the ping was cancelled
    public void ping(Ping packet, AfterContext context) {
        if (context.cancelled() || !tickTransactions.joined()) {
            return;
        }
        boolean external = context.origin() != Origin.ROOK;
        boolean bundled = external && bundleTransactions.sent(packet, inBundle(context));
        if (external && !bundled) {
            tickTransactions.externalPing(context.serial(), context.nanos());
        }
        // the pings Rook relies on have to be received in order, whoever sent them
        boolean required = !external || bundled || tickTransactions.surroundTick();
        long nanos = external ? context.nanos() : tickTransactions.lastPingNanos();
        pending.sent(packet.id(), external, required, nanos);
    }

    // a proxy forwards every packet once the client has responded to one, and may lose a delimiter before
    private boolean inBundle(AfterContext context) {
        return context.user().bundleOpen() && receivedAny();
    }

    public void bundleDelimiter(AfterContext context) {
        if (!context.cancelled()) {
            bundleTransactions.delimiter();
        }
    }

    // ticksEnded is the count of the client's ticks that ended before the pong. Rook's own pong goes no further
    public void pong(Pong pong, ListenContext context, long ticksEnded) {
        pongOutOfOrder = false;
        pongNotPending = false;
        tickInBundle = false;
        if (!pending.receive(pong.id())) {
            pongNotPending = isOwn(pong.id()) && !countedAsMissed();
            return;
        }
        if (!pending.receivedExternal()) {
            context.cancel();
        }
        missedPongs += pending.missedPings();
        pongOutOfOrder = pending.missedPings() > 0;
        receivedTicks.received(pending.lastReceived(), ticksEnded);
        tickInBundle = bundleTransactions.tickSinceFirstPong(pong.id(), ticksEnded);
        tasks.runReached(pending.lastReceived());
    }

    private boolean isOwn(int id) {
        return tickTransactions.isOwn(id) || bundleTransactions.isOwn(id);
    }

    private boolean countedAsMissed() {
        if (missedPongs == 0) {
            return false;
        }
        missedPongs--;
        return true;
    }

    public boolean allReceived() {
        return pending.allReceived();
    }

    public long lastTransactionSent() {
        return pending.lastSent();
    }

    public long lastPingNanos() {
        return tickTransactions.lastPingNanos();
    }

    public long lastTransactionReceived() {
        return pending.lastReceived();
    }

    public long receivedTick(long ping) {
        return receivedTicks.tick(ping);
    }

    public boolean receivedTickKnown(long ping) {
        return receivedTicks.contains(ping);
    }

    // when the newest ping the client received was sent, Long.MIN_VALUE before it received any
    public long viewSentAt() {
        return pending.viewSentAt();
    }

    public boolean receivedAny() {
        return pending.viewSentAt() != PendingTransactions.NONE;
    }

    public long oldestPendingAge(long nanos) {
        if (pending.allReceived()) {
            return 0;
        }
        boolean held = pending.lastReceived() >= lastBeforeHold;
        return nanos - (held ? Math.max(pending.oldestSent(), releasedAt) : pending.oldestSent());
    }

    // the pings behind this one were held, so the client can receive them only from now on
    public void released(long lastBeforeHold, long nanos) {
        this.lastBeforeHold = lastBeforeHold;
        releasedAt = nanos;
    }

    public long sentNanos(long ping) {
        return pending.sentNanos(ping);
    }

    public boolean surroundTick() {
        return tickTransactions.surroundTick();
    }
}
