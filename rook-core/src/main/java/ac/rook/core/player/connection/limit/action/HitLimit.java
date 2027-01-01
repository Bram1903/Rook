/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.action;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.pick.Pick;
import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.player.action.attack.hit.EntityHits;
import ac.rook.core.player.action.attack.hit.HitKind;
import ac.rook.core.player.connection.latency.blink.BlinkStart;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.concurrent.TimeUnit;

// what a hit may gain from the delay between what the player sees and where the server has the target
public final class HitLimit {

    private static final double UNSEEN_EXTRA_REACH = 0.2;

    private final RookPlayer player;
    private final BlinkStart blinkStart = new BlinkStart();
    private final PossiblePosition recent = new PossiblePosition();
    private final PossiblePosition seenBox = new PossiblePosition();

    public HitLimit(RookPlayer player) {
        this.player = player;
    }

    public @Nullable Limit cancels(TrackedEntity target, Pick pick, EntityHit hit, MitigationType type, long nanos) {
        if (!player.connectionLimits().enabled()) {
            return null;
        }
        double range = hit.reach().range();
        if (exceedsCompensation(target, pick, range, type, nanos)) {
            return Limit.LAG_COMPENSATION;
        }
        boolean exceeds = exceedsServerReach(target, pick, range, type, nanos)
                || exceedsReachAsSent(hit, pick, range, type, nanos)
                || exceedsServerReach(hit, pick, type, nanos)
                || exceedsSeenReach(hit, pick, range, type, nanos);
        return exceeds ? Limit.SERVER_REACH : null;
    }

    private boolean exceedsCompensation(
            TrackedEntity target, Pick pick, double range, MitigationType type, long nanos) {
        if (!player.transactions().receivedAny()) {
            return false;
        }
        long viewAge = player.latency().viewAge(nanos);
        long compensated = player.connectionLimits().compensation();
        if (viewAge <= compensated || !target.recentBox(nanos - compensated, recent)) {
            return false;
        }
        double nearest = pick.minDistance(recent);
        if (nearest <= range) {
            return false;
        }
        long view = TimeUnit.NANOSECONDS.toMillis(viewAge);
        ReachedLimit reached = new ReachedLimit(
                Limit.LAG_COMPENSATION, view, TimeUnit.NANOSECONDS.toMillis(compensated), nearest + " blocks away");
        String detail =
                String.format(Locale.ROOT, "%2$.2f blocks out of reach with %1$d ms latency", view, nearest - range);
        return player.limits().apply(reached, LimitAction.of(type), detail, nanos);
    }

    private boolean exceedsServerReach(TrackedEntity target, Pick pick, double range, MitigationType type, long nanos) {
        if (!target.recentBox(nanos, recent)) {
            return false;
        }
        double extra = player.connectionLimits().maxExtraReach();
        return cancels(pick.minSentDistance(recent), range, extra, type, nanos);
    }

    // in reach only from where a denied block may have put the player back, which nobody saw yet
    private boolean exceedsReachAsSent(EntityHit hit, Pick pick, double range, MitigationType type, long nanos) {
        return pick.minDistance(hit.target()) <= range
                && cancels(pick.minSentDistance(hit.target()), range, 0.0, type, nanos);
    }

    // the attribute the server lowered longer ago than the player's connection explains
    private boolean exceedsServerReach(EntityHit hit, Pick pick, MitigationType type, long nanos) {
        if (!player.latency().late(hit.reach().rangePing(), nanos)) {
            return false;
        }
        return cancels(pick.minDistance(hit.target()), hit.reach().serverRange(), 0.0, type, nanos);
    }

    // the others see the player come closer and hit in one moment, too late to do anything about it
    private boolean exceedsSeenReach(EntityHit hit, Pick pick, double range, MitigationType type, long nanos) {
        if (!player.latency().blink().inBurst(nanos)
                || !player.latency().measurable(nanos)
                || pick.minDistance(hit.target()) > range) {
            return false;
        }
        blinkStart.applyTo(seenBox.set(hit.target()));
        return cancels(pick.minDistance(seenBox), range, UNSEEN_EXTRA_REACH, type, nanos);
    }

    private boolean cancels(double nearest, double range, double extra, MitigationType type, long nanos) {
        if (nearest <= range + extra) {
            return false;
        }
        String detail = String.format(Locale.ROOT, "%.1f blocks away, reach is %.1f", nearest, range);
        ReachedLimit reached = new ReachedLimit(Limit.SERVER_REACH, nearest, range + extra);
        return player.limits().apply(reached, LimitAction.of(type), detail, nanos);
    }

    public void tickEnd(long nanos) {
        blinkStart.tickEnd(
                player.positions().current(), player.latency().blink().burst());
        cancelBlocked(HitKind.ATTACK, nanos);
        cancelBlocked(HitKind.INTERACT, nanos);
    }

    private void cancelBlocked(HitKind kind, long nanos) {
        EntityHits hits = kind.of(player);
        for (int index = 0; index < hits.count(); index++) {
            Identifier block = hits.get(index).pendingBefore();
            if (block != null && player.connectionLimits().enabled()) {
                double distance = hits.get(index).distance();
                String detail =
                        String.format(Locale.ROOT, "through %s, target %.1f blocks away", block.path(), distance);
                ReachedLimit reached = new ReachedLimit(Limit.WALL_HIT, distance, 0, block.path());
                if (!player.limits().cancelWaiting(reached, kind.mitigation(), detail, nanos)) {
                    return;
                }
            }
        }
    }
}
