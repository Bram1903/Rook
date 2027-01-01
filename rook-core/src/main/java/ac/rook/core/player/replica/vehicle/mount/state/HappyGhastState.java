/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount.state;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.animal.HappyGhast;

public final class HappyGhastState implements MountState {

    private final SplitState<Boolean> stationary;

    public HappyGhastState(Transactions transactions) {
        this.stationary = transactions.splitState(false);
    }

    @Override
    public void update(EntityData data) {
        Boolean still = data.get(HappyGhast.STAYS_STILL);
        if (still != null) {
            stationary.set(still);
        }
    }

    @Override
    public boolean steeredBySaddle() {
        return false;
    }

    @Override
    public TriState onStillTimeout() {
        return stationary.is(true);
    }

    @Override
    public boolean stationaryOnServer() {
        return stationary.newest();
    }
}
