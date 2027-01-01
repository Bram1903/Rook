/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.latency.target;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.SentPosition;
import lombok.Getter;

import java.util.concurrent.TimeUnit;

// the latency while the target of a combat moves away and while it comes closer. One period of either is one sample,
// as the ticks in it share their lag
public final class TargetLatency {

    private static final double MIN_MOTION = 0.03;
    private static final double MAX_MOTION = 4.0; // a teleport
    private static final double MAX_LATENCY = 1000.0;

    @Getter
    private final LatencySamples away = new LatencySamples();

    @Getter
    private final LatencySamples closer = new LatencySamples();

    private final PossiblePosition sent = new PossiblePosition();
    private int target;
    private boolean followed;
    private double targetX;
    private double targetZ;
    private boolean movesAway;
    private double periodMillis;
    private int periodTicks;
    private int periods;

    public boolean tickEnd(RookPlayer player, long nanos) {
        int before = periods;
        TrackedEntity entity = player.entities().entity(player.combat().target());
        if (entity == null || !player.combat().ongoing(nanos)) {
            followed = false;
            return false;
        }
        entity.position().newestServerPosition(sent);
        double x = sent.centerX();
        double z = sent.centerZ();
        if (followed && target == player.combat().target()) {
            moved(player, x - targetX, z - targetZ, x, z, nanos);
        } else {
            startPeriod();
        }
        followed = true;
        target = player.combat().target();
        targetX = x;
        targetZ = z;
        return periods != before;
    }

    private void moved(RookPlayer player, double motionX, double motionZ, double x, double z, long nanos) {
        SentPosition at = player.positions().current();
        double toX = x - at.x();
        double toZ = z - at.z();
        double motion = (motionX * toX + motionZ * toZ) / Math.max(Math.hypot(toX, toZ), 0.1);
        if (Math.abs(motion) < MIN_MOTION || Math.abs(motion) > MAX_MOTION) {
            return;
        }
        if (motion > 0.0 != movesAway) {
            endPeriod();
            movesAway = motion > 0.0;
        }
        double millis = TimeUnit.NANOSECONDS.toMicros(player.latency().viewAge(nanos)) / 1000.0;
        periodMillis += Math.min(millis, MAX_LATENCY);
        periodTicks++;
    }

    private void endPeriod() {
        if (periodTicks > 1) {
            (movesAway ? away : closer).add(periodMillis / periodTicks);
            periods++;
        }
        startPeriod();
    }

    private void startPeriod() {
        periodMillis = 0.0;
        periodTicks = 0;
    }

    public void clear() {
        away.clear();
        closer.clear();
    }
}
