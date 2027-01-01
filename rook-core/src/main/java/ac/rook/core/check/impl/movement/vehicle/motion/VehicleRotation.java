/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.movement.vehicle.motion;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.SimulatedTickCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.vehicle.DeltaRotation;

import java.util.Locale;

public final class VehicleRotation implements SimulatedTickCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.MOVEMENT, "Vehicle", "Rotation", "Rotated a vehicle in an impossible way")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    public void tickSimulated(RookPlayer player) {
        DeltaRotation rotation = player.simulation().deltaRotation();
        if (rotation.impossible()) {
            flagAndMitigate(player, MitigationLadder.MOVEMENT, details(rotation));
        }
    }

    private static String details(DeltaRotation rotation) {
        if (rotation.yawOffset() == 0.0) {
            return String.format(Locale.ROOT, "pitch is off by %.2f degrees", rotation.pitchOffset());
        }
        return String.format(
                Locale.ROOT,
                "rotated %.2f degrees, possible is %.2f to %.2f",
                rotation.rotated(),
                rotation.possible().min(),
                rotation.possible().max());
    }
}
