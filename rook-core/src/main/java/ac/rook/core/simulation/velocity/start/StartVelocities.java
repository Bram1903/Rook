/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.start;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.protocol.release.Protocol;
import org.jspecify.annotations.Nullable;

public final class StartVelocities {

    private final MountVelocities mount;
    private final DismountVelocities dismount;
    private final TeleportVelocities teleport = new TeleportVelocities();
    private final PossibleVelocities fromTeleport = new PossibleVelocities();

    public StartVelocities(MountVelocities mount, Protocol protocol) {
        this.mount = mount;
        this.dismount = new DismountVelocities(protocol);
    }

    public @Nullable PossibleVelocities of(Tick tick, PossibleVelocities previous) {
        if (tick.vehicle().mounting()) {
            return mount.atRest();
        }
        dismount(tick, previous);
        if (!tick.teleports().teleported()) {
            return previous;
        }
        boolean known = teleport.collect(tick, previous, fromTeleport);
        if (dismounted(tick)) {
            dismount.collect(tick, fromTeleport);
            return fromTeleport;
        }
        return known ? fromTeleport : null;
    }

    // a rider goes on by its own motion, and not by that of its mount
    public void dismount(Tick tick, PossibleVelocities velocities) {
        if (dismounted(tick)) {
            velocities.clear();
            dismount.collect(tick, velocities);
        }
    }

    private static boolean dismounted(Tick tick) {
        return tick.vehicle().dismounted() && !tick.vehicle().dismountedEarlier();
    }
}
