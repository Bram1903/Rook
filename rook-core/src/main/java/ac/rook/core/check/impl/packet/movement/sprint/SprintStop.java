/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.sprint;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.SimulatedTickCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.result.SprintConditions;

// a sprint that vanilla ends goes on for the server until the client sends the stop, and each hit has its knockback
public final class SprintStop implements SimulatedTickCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Sprint", "Stop", "Did not stop sprinting when required")
            .alertAt(3, 10)
            .gradualMitigations()
            .withoutLastingMitigations();

    @Override
    public void tickSimulated(RookPlayer player) {
        boolean continued = player.flags().sprintChangesThisTick() == 0
                && player.simulation().result().tick().sprint().wasSprinting().isTrue();
        if (continued && SprintConditions.stops(player)) {
            flagAndMitigate(player, MitigationLadder.SPRINT, MitigationLadder.ATTACK, "");
        }
    }
}
