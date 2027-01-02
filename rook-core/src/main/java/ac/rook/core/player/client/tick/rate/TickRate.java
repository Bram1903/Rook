/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.rate;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.level.LevelListener;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.world.state.TickingState;
import ac.rook.protocol.packet.play.clientbound.world.state.TickingStep;

import java.util.Comparator;

public final class TickRate implements LevelListener {

    public static final int TICKS_PER_SECOND = 20; // SharedConstants.TICKS_PER_SECOND, what /tick rate starts from
    public static final long NANOS_PER_SECOND = 1_000_000_000L;

    // DeltaTracker.Timer is made at this, and Minecraft.getTickTargetMillis never goes below it
    public static final long DEFAULT_INTERVAL = NANOS_PER_SECOND / TICKS_PER_SECOND;

    private static final Comparator<RateState> BY_INTERVAL = Comparator.comparingLong(RateState::interval);
    private static final Comparator<RateState> BY_RATE_INTERVAL = Comparator.comparingLong(RateState::rateInterval);
    private static final Comparator<RateState> BY_FROZEN = Comparator.comparing(RateState::frozen);
    private static final Comparator<RateState> BY_TICK_RATE = Comparator.comparingDouble(RateState::tickRate);
    private static final long UNKNOWN = Long.MAX_VALUE;

    private final Transactions transactions;
    private final SplitState<RateState> state;
    private boolean stepping;
    private long stepTicksLeft;
    private long stepsSent;
    private long lastIrregularTick = Long.MIN_VALUE;
    private long frozenUntil;

    public TickRate(Transactions transactions) {
        this.transactions = transactions;
        this.state = transactions.splitState(RateState.DEFAULT);
    }

    public long minInterval() {
        return state.min(BY_INTERVAL).interval();
    }

    // a frozen level still steps at its rate, which is never shorter than the frozen one
    public long maxInterval() {
        long maxInterval = state.max(BY_INTERVAL).interval();
        return stepping ? Math.max(maxInterval, state.max(BY_RATE_INTERVAL).rateInterval()) : maxInterval;
    }

    public void tickingState(TickingState packet, AfterContext context) {
        if (!context.cancelled()) {
            state.set(new RateState(packet.tickRate(), packet.frozen()));
        }
    }

    // TickRateManager.tick latches runsNormally before it counts a step down, so the last step's interval holds for one
    // tick more
    public void tickingStep(TickingStep packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        int steps = packet.tickSteps();
        long sent = ++stepsSent;
        stepping = true;
        stepTicksLeft = UNKNOWN;
        transactions.queueToPostPing(() -> {
            if (stepsSent == sent) {
                stepTicksLeft = steps + 1L;
            }
        });
    }

    // every client tick since stepped each entity once: TickRateManager.isEntityFrozen, getRelativeTickSpeed
    public boolean regularSince(long tick) {
        return lastIrregularTick < tick && !mayBeFrozen();
    }

    // the first client tick since which none can have left an entity out: TickRateManager.isEntityFrozen
    public long frozenUntil() {
        return mayBeFrozen() ? Long.MAX_VALUE : frozenUntil;
    }

    public boolean serverFrozen() {
        return state.newest().frozen();
    }

    public boolean mayBeFrozen() {
        return state.max(BY_FROZEN).frozen();
    }

    public boolean blockEntitiesMayTick() {
        return stepping || !state.min(BY_FROZEN).frozen();
    }

    public void tickEnd(long tick) {
        if (mayBeFrozen()) {
            frozenUntil = tick + 1;
        }
        if (stepping || mayBeFrozen() || state.max(BY_TICK_RATE).tickRate() > TICKS_PER_SECOND) {
            lastIrregularTick = tick;
        }
        if (stepping && stepTicksLeft != UNKNOWN && --stepTicksLeft <= 0) {
            stepping = false;
        }
    }

    // a new ClientLevel makes a new TickRateManager, at 20 a second, unfrozen and with no step, until the server sends
    // its own again
    @Override
    public void newLevel() {
        state.set(RateState.DEFAULT);
        long stepsBefore = stepsSent;
        transactions.queueToPostPing(() -> stepping = stepping && stepsSent != stepsBefore);
    }
}
