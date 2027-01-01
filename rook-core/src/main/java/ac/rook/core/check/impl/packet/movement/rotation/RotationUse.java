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
import ac.rook.core.player.action.aim.pick.Pick;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.geometry.direction.Rotation;

public final class RotationUse implements SimulatedTickCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Rotation", "Use", "Used an item with the wrong rotation")
            .alertAt(1, 5)
            .banAt(10);

    @Override
    public void tickSimulated(RookPlayer player) {
        Pick pick = player.trackers().pick();
        Rotation use = player.rotations().differentUse(pick.vehicleRotation(), !pick.rotatedByVehicle());
        if (use == null || !sendsRotation(player)) {
            return;
        }
        SentPosition now = player.positions().current();
        String details = "item use " + use.yaw() + " " + use.pitch() + ", player " + now.yaw() + " " + now.pitch();
        flagAndMitigate(player, MitigationLadder.ITEM_USE, details);
    }

    // LocalPlayer.tick
    private static boolean sendsRotation(RookPlayer player) {
        Tick tick = player.simulation().result().tick();
        return player.clientLoad().loaded().isTrue()
                && tick.removed().or(tick.otherCamera()).isFalse();
    }
}
