/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.latency.blink;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.SentPosition;

final class TargetApproach {

    private static final double BASELINE_TICKS = 100.0;
    private static final double MAX_MOTION = 2.0; // a teleport

    private final PossiblePosition target = new PossiblePosition();
    private double x;
    private double z;
    private double baselinePerTick;
    private double startBaseline;
    private double sinceStart;
    private int ticks;

    void tick(RookPlayer player, boolean inCombat) {
        double gained = inCombat ? gained(player) : 0.0;
        if (inCombat) {
            baselinePerTick += (gained - baselinePerTick) / BASELINE_TICKS;
        }
        sinceStart += gained;
        ticks++;
        x = player.positions().current().x();
        z = player.positions().current().z();
    }

    private double gained(RookPlayer player) {
        TrackedEntity entity = player.entities().entity(player.combat().target());
        if (entity == null) {
            return 0.0;
        }
        entity.position().newestServerPosition(target);
        SentPosition at = player.positions().current();
        double before = Math.hypot(target.centerX() - x, target.centerZ() - z);
        double after = Math.hypot(target.centerX() - at.x(), target.centerZ() - at.z());
        return Math.abs(before - after) < MAX_MOTION ? before - after : 0.0;
    }

    void start() {
        sinceStart = 0.0;
        ticks = 0;
        startBaseline = baselinePerTick;
    }

    double overBaseline() {
        return sinceStart - startBaseline * ticks;
    }
}
