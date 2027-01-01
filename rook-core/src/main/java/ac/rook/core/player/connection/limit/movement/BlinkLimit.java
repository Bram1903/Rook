/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.movement;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.latency.blink.Blink;
import ac.rook.core.simulation.setback.Setback;
import ac.rook.core.simulation.tick.Tick;

import java.util.Locale;

public final class BlinkLimit {

    private static final double DISTANCE_PER_TICK = 0.45; // sprint jumping goes 0.36

    private final RookPlayer player;
    private final ConfigHolder config;
    private final Blink blink;

    public BlinkLimit(RookPlayer player, ConfigHolder config) {
        this.player = player;
        this.config = config;
        this.blink = player.latency().blink();
    }

    public void tickEnd() {
        if (blink.begins()) {
            player.simulation().setback().startBlink();
        }
    }

    public void setBack(long nanos) {
        if (!applies()) {
            blink.restart();
            return;
        }
        Setback setback = player.simulation().setback();
        if (!walks()) {
            setback.startBlink();
            return;
        }
        double distance = setback.blinkDistance();
        if (distance <= maxDistance() || !exceeded(nanos)) {
            return;
        }
        String detail = String.format(Locale.ROOT, "%.1f blocks at once", distance);
        ReachedLimit reached = new ReachedLimit(Limit.BLINK, distance, maxDistance());
        if (player.limits().setBack(reached, setback.blinkPath(nanos), detail, nanos)) {
            setback.startBlink();
        }
    }

    public boolean cancels(MitigationType type, long nanos) {
        if (!exceeded(nanos) || !applies()) {
            return false;
        }
        ReachedLimit reached = new ReachedLimit(Limit.BLINK, 0, maxDistance());
        return player.limits().applyUnrecorded(reached, LimitAction.of(type), "too many ticks at once", nanos);
    }

    private int maxTicks() {
        return config.current().connection().maxBlinkTicks();
    }

    private double maxDistance() {
        return maxTicks() * DISTANCE_PER_TICK;
    }

    private boolean applies() {
        Tick tick = player.simulation().result().tick();
        return tick != null
                && !tick.spawn().newPlayer()
                && !tick.teleports().teleported()
                && !player.clientLoad().loading()
                && player.ticks().rate().regularSince(player.ticks().count() - 1);
    }

    // a vehicle or a flight goes further than that in the ticks a slow connection brings at once
    private boolean walks() {
        Tick tick = player.simulation().result().tick();
        return !tick.mover().vehicle()
                && tick.flight().flying().isFalse()
                && tick.flight().fallFlying().isFalse();
    }

    private boolean exceeded(long nanos) {
        return maxTicks() > 0
                && blink.longerThan(maxTicks(), nanos)
                && !player.serverTicks().stalled(nanos)
                && player.connectionLimits().enabled();
    }
}
