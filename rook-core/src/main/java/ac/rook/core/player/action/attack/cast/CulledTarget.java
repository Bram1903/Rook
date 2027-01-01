/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.cast;

import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.player.action.attack.hit.HitKind;

// TODO remove with CulledPath
// Looks for a wind charge the hit missed where EntityCulling before 1.12.0 may have left it
public final class CulledTarget {

    private final HitCast cast;

    public CulledTarget(HitCast cast) {
        this.cast = cast;
    }

    public void fromPosition(EntityHit hit, HitKind kind) {
        for (int culled = 1; hit.outOfReach() && culled <= hit.culledPath().ticks(); culled++) {
            hit.cullTicks(culled);
            cast.fromPosition(hit, kind);
        }
        if (hit.outOfReach() && hit.culledTicks() > 0) {
            hit.cullTicks(0);
            cast.fromPosition(hit, kind);
        }
    }

    public void alongLook(EntityHit hit, HitKind kind) {
        int before = hit.culledTicks();
        for (int culled = 0; hit.missed() && culled <= hit.culledPath().ticks(); culled++) {
            alongLook(hit, kind, culled);
        }
        if (hit.missed() && hit.culledTicks() != before) {
            alongLook(hit, kind, before);
        }
    }

    private void alongLook(EntityHit hit, HitKind kind, int culled) {
        hit.cullTicks(culled);
        cast.fromPosition(hit, kind);
        if (!hit.outOfReach()) {
            cast.alongLook(hit);
        }
    }
}
