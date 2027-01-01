/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount.state.boost;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Boost {

    private final SplitState<BoostStart> starts;
    private final Transactions transactions;
    private final ClientTicks ticks;
    private final boolean zeroEnds;

    private long nextSteered;

    public Boost(Transactions transactions, ClientTicks ticks, Protocol protocol) {
        this.starts = transactions.splitState(BoostStart.NONE);
        this.transactions = transactions;
        this.ticks = ticks;
        this.zeroEnds = protocol.isAtLeast(Release.V26_4); // ItemBasedSteering.onSynced
    }

    public int possibleCount() {
        return starts.possibleCount();
    }

    public BoostStart possible(int index) {
        return starts.possible(index);
    }

    // ItemBasedSteering.tickBoost runs only in a tick somebody steers, so the boost pauses in the others
    public void steered() {
        long tick = ticks.count();
        for (int index = 0; index < starts.possibleCount(); index++) {
            starts.possible(index).paused(nextSteered, tick);
        }
        nextSteered = tick + 1;
    }

    public void update(EntityData data, EntityDataField<Integer> boostTime) {
        Integer total = data.get(boostTime);
        if (total == null) {
            return;
        }
        if (zeroEnds && total <= 0) {
            starts.set(BoostStart.NONE);
            return;
        }
        BoostStart start = new BoostStart(total);
        starts.set(start);
        transactions.queueToPrePing(() -> start.earliest(ticks.count() + 1));
        transactions.queueToPostPing(() -> start.latest(ticks.count() + 1));
    }
}
