/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.result;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import org.jspecify.annotations.Nullable;

public final class UncheckedTicks {

    public @Nullable UncheckedReason reason(Tick tick) {
        if (tick.spawn().newPlayer()) {
            return UncheckedReason.NEW_PLAYER;
        }
        return tick.mover().vehicle() ? vehicleReason(tick) : playerReason(tick);
    }

    private static @Nullable UncheckedReason vehicleReason(Tick tick) {
        return tick.vehicle().teleporting() ? UncheckedReason.VEHICLE_TELEPORT : null;
    }

    private static @Nullable UncheckedReason playerReason(Tick tick) {
        if (tick.vehicle().passenger().canBeTrue()) {
            return tick.vehicle().moved() ? UncheckedReason.VEHICLE_NOT_STEERED : UncheckedReason.PASSENGER;
        }
        if (tick.exempt()) {
            return UncheckedReason.EXEMPT;
        }
        if (tick.flightUnchecked()) {
            return UncheckedReason.FLYING;
        }
        if (tick.otherCamera().isUnknown() || tick.cameraReturned()) {
            return UncheckedReason.CAMERA;
        }
        if (tick.spectator().isUnknown()) {
            return UncheckedReason.SPECTATOR;
        }
        if (tick.pose().sleepUpdated()) {
            return UncheckedReason.BED;
        }
        if (!tick.entitiesTicked() && tick.knockbacks().mayApply(Knockback.Kind.HOOK_PULL)) {
            return UncheckedReason.HOOK_PULL_UNTICKED;
        }
        return null;
    }
}
