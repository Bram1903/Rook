/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.cast;

import ac.rook.core.player.action.aim.pick.Pick;
import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.player.action.attack.hit.EntityReach;
import ac.rook.core.player.action.attack.hit.HitKind;
import ac.rook.core.player.action.attack.reach.PickMotion;
import ac.rook.core.ray.Ray;
import ac.rook.core.simulation.result.offset.Offsets;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

public final class HitCast {

    private final Pick pick;
    private final PickMotion motion;

    public HitCast(Pick pick, PickMotion motion) {
        this.pick = pick;
        this.motion = motion;
    }

    // Minecraft.startAttack calls AttackRange.isInRange where the pick met the target, a use does not
    public void fromPosition(EntityHit hit, HitKind kind) {
        EntityReach reach = hit.reach();
        double minDistance = pick.minDistance(hit.target());
        hit.minDistance(minDistance);
        hit.outOfReach(hit.reachUnknown() == null && minDistance > reach.range());
        hit.tooClose(kind == HitKind.ATTACK
                && hit.unknown() == null
                && reach.min() > 0.0
                && pick.maxDistance(hit.target()) < reach.min());
    }

    public void alongLook(EntityHit hit) {
        pick.look(hit.tick());
        boolean clear = false;
        for (int aim = 0; aim < pick.aims(); aim++) {
            hit.point().cast(pick, aim);
            double distance = pick.nearest(aim, hit.target(), hit.reach().margin());
            if (distance == Ray.NO_HIT || stopped(hit, aim, distance)) {
                continue;
            }
            hit.nearest(Math.min(hit.nearest(), distance));
            hit.pickedInMotion(hit.pickedInMotion() || pickedInMotion(hit.reach(), aim, distance));
            Identifier pending = clear ? null : pendingBefore(hit, aim, distance);
            clear |= pending == null;
            hit.pendingBefore(clear ? null : pending);
        }
    }

    // ProjectileUtil.getHitEntitiesAlong
    private boolean pickedInMotion(EntityReach reach, int aim, double distance) {
        return reach.picked() > 0.0
                && distance <= reach.picked() + motion.along(pick.viewVector(aim)) + Offsets.TOLERANCE;
    }

    // from where a denied block may have put the player back, the server still has what stops the others
    private @Nullable Identifier pendingBefore(EntityHit hit, int aim, double distance) {
        if (!pick.unsent(aim)) {
            return pick.pendingBlockBefore(aim, distance);
        }
        return hit.pendingBefore() != null ? hit.pendingBefore() : hit.stoppedBy();
    }

    // AttackRange.getClosesetHit, the pick with a spear, looks through other entities but not through a block
    private boolean stopped(EntityHit hit, int aim, double distance) {
        double margin = hit.reach().margin();
        Identifier before = hit.reach().pickMayUseItem()
                ? pick.blockBefore(aim, distance, hit.target(), margin)
                : pick.stopBeforeEntity(aim, distance, hit.target(), margin, hit.targetId(), hit.ignored());
        if (before == null) {
            return false;
        }
        hit.stoppedBy(before);
        return true;
    }
}
