/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.rotation;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.SimulatedTickCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;

import java.util.Locale;

public final class RotationBoat implements SimulatedTickCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Rotation", "Boat", "Rotated further than possible in a boat")
            .alertAt(3, 10)
            .banAt(10);

    @Override
    public void tickSimulated(RookPlayer player) {
        double excess = player.rotations().boatExcess(player.ticks().count());
        if (excess > 0.0) {
            flagAndMitigate(
                    player, MitigationLadder.MOVEMENT, String.format(Locale.ROOT, "%.3f degrees too far", excess));
        }
    }
}
