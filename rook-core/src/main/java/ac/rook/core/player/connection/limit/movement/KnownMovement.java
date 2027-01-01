/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.movement;

import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.player.RookPlayer;

import java.util.concurrent.TimeUnit;

// ServerPlayer.lastKnownClientMovement, the speed of a held spear. The server clears it at a tick end without a move,
// and a client that sends nothing ends no tick
public final class KnownMovement {

    private static final long MAX_AGE = TimeUnit.MILLISECONDS.toNanos(250);

    private final RookPlayer player;
    private final MitigationActions actions;
    private long clearedAt;

    public KnownMovement(RookPlayer player, MitigationActions actions) {
        this.player = player;
        this.actions = actions;
    }

    public void serverTickStart(long nanos) {
        long age = Math.min(player.latency().blink().sinceTickEnd(nanos), nanos - clearedAt);
        if (age > MAX_AGE
                && player.connectionLimits().enabled()
                && !player.limits().exempt(Limit.BLINK, nanos)) {
            clearedAt = nanos;
            actions.clearKnownMovement(player.user());
        }
    }
}
