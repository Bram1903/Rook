/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.combat;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.player.action.attack.hit.EntityHits;
import ac.rook.core.player.action.attack.hit.HitKind;
import ac.rook.protocol.registry.Identifier;

import java.util.Locale;

public final class HitRaycast implements TickEndCheck {

    public static final CheckInfo ATTACK = CheckInfo.of(
                    CheckCategory.COMBAT, "Attack", "Raycast", "Hit an entity without looking at it")
            .alertAt(1, 5)
            .banAt(50);
    public static final CheckInfo INTERACT = CheckInfo.of(
                    CheckCategory.COMBAT, "Interact", "Raycast", "Interacted with an entity without looking at it")
            .alertAt(1, 5)
            .banAt(50)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private final HitKind kind;

    public HitRaycast(HitKind kind) {
        this.kind = kind;
    }

    @Override
    public void tickEnd(RookPlayer player) {
        EntityHits hits = kind.of(player);
        for (int index = 0; index < hits.count(); index++) {
            EntityHit hit = hits.get(index);
            if (hit.hits().isFalse() && !player.mitigations().active(kind.mitigation())) {
                flagAndMitigate(player, kind.ladder(), details(hit));
            }
        }
    }

    private static String details(EntityHit hit) {
        Identifier stoppedBy = hit.stoppedBy();
        if (stoppedBy != null) {
            return String.format(
                    Locale.ROOT, "through %s, target %.3f blocks away", stoppedBy.path(), hit.minDistance());
        }
        return String.format(Locale.ROOT, "not looking at the target, %.3f blocks away", hit.minDistance());
    }
}
