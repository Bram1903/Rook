/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player;

import ac.rook.core.player.client.load.ClientLoad;
import ac.rook.core.player.replica.status.health.Health;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

public final class PlayerDeath {

    private static final int REMOVED_AT = 20; // LocalPlayer.tickDeath

    private final Health health;
    private final ClientLoad clientLoad;
    private int minDeathTime;
    private int maxDeathTime;
    private boolean wasDying;

    public PlayerDeath(Health health, ClientLoad clientLoad) {
        this.health = health;
        this.clientLoad = clientLoad;
    }

    public void mayBeNewPlayer() {
        minDeathTime = 0;
        wasDying = false;
    }

    public void newPlayer() {
        mayBeNewPlayer();
        maxDeathTime = 0;
    }

    // LocalPlayer.tick, LivingEntity.baseTick
    public TriState applyTo(Tick tick) {
        TriState dead = health.deadOrDying().is(true);
        TriState ticked = clientLoad.loaded();
        boolean dying = dead.isTrue() && ticked.isTrue();
        minDeathTime += dying && wasDying ? 1 : 0;
        maxDeathTime += dead.canBeTrue() && ticked.canBeTrue() ? 1 : 0;
        wasDying = dying;
        tick.removed(removed());
        return dead;
    }

    private TriState removed() {
        if (minDeathTime >= REMOVED_AT) {
            return TriState.TRUE;
        }
        return maxDeathTime >= REMOVED_AT ? TriState.UNKNOWN : TriState.FALSE;
    }
}
