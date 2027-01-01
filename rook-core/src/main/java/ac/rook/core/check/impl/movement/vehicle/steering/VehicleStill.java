/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.movement.vehicle.steering;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.player.replica.vehicle.mount.Steering;
import ac.rook.core.state.TriState;

public final class VehicleStill extends SteeringCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.MOVEMENT, "Vehicle", "Still", "Steered a happy ghast that was staying still")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    TriState cannotSteer(Steering steering) {
        return steering.onStillTimeout();
    }
}
