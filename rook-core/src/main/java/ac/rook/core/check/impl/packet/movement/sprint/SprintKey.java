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
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.input.Input;

// LocalPlayer.aiStep starts a sprint with the sprint key down, or as the forward key is pressed again
public final class SprintKey implements SimulatedTickCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Sprint", "Key", "Started sprinting without pressing a key")
            .alertAt(50, 200);

    private boolean slowedBefore;

    @Override
    public void tickSimulated(RookPlayer player) {
        Tick tick = player.simulation().result().tick();
        boolean noKey = !tick.keys().any(Input::sprint) && tick.previousKeys().all(Input::forwardImpulse);
        if (player.flags().sprintStarted() && noKey && !slowedBefore && keysKnown(player, tick)) {
            flagAndMitigate(player, MitigationLadder.SPRINT, "");
        }
        slowedBefore = player.user().protocol().isBefore(Release.V1_21_5) && maySlow(tick);
    }

    private static boolean keysKnown(RookPlayer player, Tick tick) {
        return !tick.spawn().newPlayer()
                && player.clientLoad().loaded().isTrue()
                && player.vehicle().riding().isFalse()
                && !tick.vehicle().dismounted();
    }

    // LocalPlayer.hasEnoughImpulseToStartSprinting reads the slowed keys of the tick before, up to 1.21.4
    private static boolean maySlow(Tick tick) {
        return tick.usingItem().canBeTrue()
                || tick.keys().any(Input::shift)
                || tick.pose().slowed().canBeTrue();
    }
}
