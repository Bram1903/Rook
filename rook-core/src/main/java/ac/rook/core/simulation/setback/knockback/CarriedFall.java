/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.knockback;

import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.protocol.geometry.vector.Vector3d;

record CarriedFall(Location from, Vector3d motion, long startedAt) {

    CarriedFall(Location from, Vector3d motion) {
        this(new Location().set(from), motion, 0);
    }

    CarriedFall startedAt(long nanos) {
        return new CarriedFall(from, motion, nanos);
    }

    int ticksUntil(PendingKnockback knockback) {
        long ticks = Math.round((double) (knockback.sentAt() - startedAt) / TickRate.DEFAULT_INTERVAL);
        return Math.clamp(ticks, 0, KnockbackPath.MAX_TICKS);
    }
}
