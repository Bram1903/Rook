/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.movement.vehicle.motion;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.SentPosition;

// LocalPlayer.tick sends a passenger's rotation and right behind it the move of a vehicle it steers
public final class VehicleMissing implements TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.MOVEMENT, "Vehicle", "Missing", "Did not send a movement of the vehicle")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    public void tickEnd(RookPlayer player) {
        SentPosition sent = player.positions().current();
        boolean onlyRotated = sent.rotationSent() && !sent.positionSent() && !sent.teleported();
        if (onlyRotated
                && !player.vehicle().moves().current().sent()
                && player.steering().certainlySteers()) {
            flagAndMitigate(player, MitigationLadder.MOVEMENT, player.steering().mountName());
        }
    }
}
