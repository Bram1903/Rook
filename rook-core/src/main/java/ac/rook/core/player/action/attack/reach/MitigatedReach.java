/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.reach;

import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.pick.Pick;
import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.player.action.attack.hit.HitKind;

// what an attack reaches while a check has lowered it. The client does not know, so its hit is only dropped
public final class MitigatedReach {

    private static final Mitigation MITIGATION = Mitigation.ATTACK_REACH_LONG;

    private final RookPlayer player;

    public MitigatedReach(RookPlayer player) {
        this.player = player;
    }

    public boolean cancels(EntityHit hit, HitKind kind, Pick pick, long nanos) {
        return kind == HitKind.ATTACK
                && player.mitigations().active(MITIGATION, nanos)
                && pick.minDistance(hit.target()) > hit.reach().range() * MITIGATION.strength();
    }
}
