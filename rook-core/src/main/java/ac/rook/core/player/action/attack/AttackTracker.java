/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack;

import ac.rook.core.entity.PickableTypes;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.pick.Pick;
import ac.rook.core.player.action.attack.cast.CulledTarget;
import ac.rook.core.player.action.attack.cast.HitCast;
import ac.rook.core.player.action.attack.cast.HitReasons;
import ac.rook.core.player.action.attack.cast.SentPoint;
import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.player.action.attack.hit.EntityHits;
import ac.rook.core.player.action.attack.hit.HitKind;
import ac.rook.core.player.action.attack.hit.HitReason;
import ac.rook.core.player.action.attack.reach.ItemReach;
import ac.rook.core.player.action.attack.reach.MitigatedReach;
import ac.rook.core.player.action.attack.reach.PickMotion;
import ac.rook.core.player.connection.limit.action.HitLimit;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.world.entity.Attribute;
import org.jspecify.annotations.Nullable;

// where attacks and interacts come in. Each becomes an EntityHit that is decided from the position at once, and from
// the look once the tick has ended
public final class AttackTracker {

    private final RookPlayer player;
    private final Pick pick;
    private final HitReasons reasons;
    private final ItemReach reach;
    private final HitCast cast;
    private final CulledTarget culledTarget;
    private final HitLimit limits;
    private final MitigatedReach mitigatedReach;

    public AttackTracker(RookPlayer player, Pick pick) {
        this.player = player;
        this.pick = pick;
        this.reasons = new HitReasons(player);
        PickMotion motion = new PickMotion(player);
        this.reach = new ItemReach(player.attributes(), player.inventory(), motion);
        this.cast = new HitCast(pick, motion);
        this.culledTarget = new CulledTarget(cast);
        this.limits = player.connectionLimits().hits();
        this.mitigatedReach = new MitigatedReach(player);
    }

    public void attack(int targetId, long nanos) {
        EntityHit hit = add(HitKind.ATTACK, targetId, nanos);
        TrackedEntity target = player.entities().entity(targetId);
        boolean impossible = hit != null && hit.outOfReach();
        if (target != null && !impossible) {
            target.position().rotatedByPlayer();
        }
    }

    // MultiPlayerGameMode.interactAt and interact, each once a hand, all on the one pick
    public void interact(Interact packet, long nanos) {
        int targetId = packet.entityId();
        if (player.interactions().find(targetId) != null) {
            player.interactions().clearNewest();
            return;
        }
        EntityHit hit = add(HitKind.INTERACT, targetId, nanos);
        TrackedEntity target = player.entities().entity(targetId);
        boolean pointSent = packet.position() != null;
        if (hit != null && target != null && pointSent && PickableTypes.exact(target.type())) {
            SentPoint.update(packet, target, hit);
        }
    }

    public void tickEnd(long nanos) {
        look(HitKind.ATTACK);
        look(HitKind.INTERACT);
        limits.tickEnd(nanos);
    }

    private @Nullable EntityHit add(HitKind kind, int targetId, long nanos) {
        if (player.mitigations().active(kind.mitigation(), nanos)) {
            kind.of(player).cancelled();
            return null;
        }
        EntityHit hit = kind.of(player).take(targetId, player.ticks().count() + 1);
        TrackedEntity target = player.entities().entity(targetId);
        HitReason unknown = target == null ? HitReason.TARGET_MAY_BE_ABSENT : reasons.atAttack(target);
        if (target == null || unknown != null) {
            hit.unknown(unknown);
            return hit;
        }
        updateTarget(hit, kind, target);
        cast.fromPosition(hit, kind);
        culledTarget.fromPosition(hit, kind);
        Limit limit = limits.cancels(target, pick, hit, kind.mitigation(), nanos);
        if (limit != null) {
            hit.cancelledBy(CancelReason.of(limit));
        } else if (mitigatedReach.cancels(hit, kind, pick, nanos)) {
            hit.cancelledBy(CancelReason.of(Mitigation.ATTACK_REACH_LONG));
        }
        return hit;
    }

    private void updateTarget(EntityHit hit, HitKind kind, TrackedEntity target) {
        pick.start(hit.tick());
        PossiblePosition box = target.boundingBox(hit.tick(), hit.target());
        hit.culledPath(target.position().culledPath());
        double radius = PickableTypes.pickRadius(target.type(), player.user().data());
        if (radius > 0.0) { // Player.isWithinEntityInteractionRange measures to the box without it
            double range = player.attributes().min(Attribute.ENTITY_INTERACTION_RANGE);
            hit.outOfInteraction(pick.maxDistance(box) > range);
            box.inflate(radius);
        }
        reach.applyTo(hit.reach());
        if (kind == HitKind.ATTACK) {
            hit.ignored(player.pickRules().attack(target, hit.tick()));
        }
    }

    private void look(HitKind kind) {
        EntityHits hits = kind.of(player);
        hits.tickEnd(player.ticks().count());
        HitReason atLook = reasons.atLook();
        for (int index = 0; index < hits.count(); index++) {
            EntityHit hit = hits.get(index);
            if (hit.outOfReach()) {
                continue;
            }
            if (atLook != null) {
                hit.unknown(atLook);
            }
            if (hit.unknown() == null) {
                cast.alongLook(hit);
                culledTarget.alongLook(hit, kind);
            }
        }
    }
}
