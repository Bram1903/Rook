/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit.reached;

import ac.rook.core.entity.EntityPush;
import ac.rook.core.math.Span;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.tick.Tick;

import java.util.Locale;

// a client that loads its level keeps every push of the entities it touches for its first move, for as long as it loads
public final class LoadingPushLimit {

    private static final double MAX_PUSH = 0.4F; // LivingEntity.hurtServer, the knockback of one hit

    private final RookPlayer player;
    private double push;

    public LoadingPushLimit(RookPlayer player) {
        this.player = player;
    }

    public void tickSimulated(long nanos) {
        Tick tick = player.simulation().result().tick();
        if (tick.spawn().newPlayer()) {
            boolean keepsMotion =
                    !tick.spawn().firstTick() && tick.vehicle().passenger().isFalse(); // Entity.rideTick
            push = (keepsMotion ? push : 0.0) + max(tick.entityPush());
            return;
        }
        if (push > MAX_PUSH
                && Math.hypot(tick.movedX(), tick.movedZ()) > MAX_PUSH
                && player.recording().mitigates()) {
            String details = String.format(Locale.ROOT, "pushed by %.2f", push);
            player.limits().setBack(new ReachedLimit(Limit.LOADING_PUSH, push, MAX_PUSH, details), details, nanos);
        }
        push = 0.0;
    }

    private static double max(EntityPush push) {
        return Math.hypot(max(push.x()), max(push.z()));
    }

    private static double max(Span axis) {
        return Math.max(-axis.min(), axis.max());
    }
}
