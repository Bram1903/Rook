/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.knockback;

import ac.rook.core.math.Area;
import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.core.simulation.velocity.knockback.HookPull;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.Getter;

@Getter
final class PendingKnockback {

    private static final int MIN_TICKS = 15; // a hit on the ground, with what it slides on
    private static final double GRAVITY = 0.08; // Attributes.GRAVITY

    private final long number;
    private final long sentAt;
    private final boolean replaces;
    private final Area motion = new Area();
    private final Location from = new Location();
    private final int maxAge;
    private Vector3d motionBefore = Vector3d.ZERO;
    private boolean received;
    private boolean overwritten;
    private int age;

    PendingKnockback(Knockback sent) {
        this.number = sent.number();
        this.sentAt = sent.sentAt();
        this.replaces = sent.kind() == Knockback.Kind.SET;
        motion.set(sent.motion());
        if (sent.kind() == Knockback.Kind.HOOK_PULL) {
            HookPull.apply(sent, motion);
        }
        this.maxAge = Math.max(MIN_TICKS, ticksInAir(motion.y().max()));
    }

    private static int ticksInAir(double upward) {
        double motion = upward;
        double height = 0.0;
        int ticks = 0;
        while (height >= 0.0 && ticks < KnockbackPath.MAX_TICKS) {
            height += motion;
            motion = (motion - GRAVITY) * AirTravel.VERTICAL_AIR_DRAG;
            ticks++;
        }
        return ticks;
    }

    boolean over() {
        return age > maxAge;
    }

    int ticksLeft() {
        return Math.max(0, maxAge - age);
    }

    // whether the client moved with it in a tick that fits, where it had this one for certain
    boolean followed(long newestCertain) {
        return received && !overwritten && number <= newestCertain;
    }

    void receive(Location location, Vector3d remainingMotion) {
        from.set(location);
        motionBefore = remainingMotion;
        received = true;
    }

    void overwrite(Location location) {
        receive(location, Vector3d.ZERO);
        overwritten = true;
        age = 0;
    }

    void tick() {
        if (received) {
            age++;
        }
    }

    int ticksSince(long nanos) {
        return Math.clamp((nanos - sentAt) / TickRate.DEFAULT_INTERVAL, 0, KnockbackPath.MAX_TICKS);
    }

    // as the server sent them, and one where the client may have had two of the same tick apart
    int ticksUntil(PendingKnockback next) {
        long ticks = Math.round((double) (next.sentAt - sentAt) / TickRate.DEFAULT_INTERVAL);
        int minTicks = received && next.received && age > next.age ? 1 : 0;
        return Math.clamp(ticks, minTicks, KnockbackPath.MAX_TICKS);
    }
}
