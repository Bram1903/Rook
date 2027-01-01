/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.health;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import lombok.Getter;

@Getter
public final class Health {

    // LivingEntity.isDeadOrDying
    private final SplitState<Boolean> deadOrDying;
    private final RespawnScreen respawnScreen;

    public Health(Transactions transactions, ClientTicks ticks) {
        this.deadOrDying = transactions.splitState(false);
        this.respawnScreen = new RespawnScreen(transactions, ticks);
    }
}
