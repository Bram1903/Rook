/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.rotation;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.RotationCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.geometry.direction.Rotation;

public final class RotationRepeat implements RotationCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Rotation", "Repeat", "Sent the same rotation twice")
            .alertAt(1, 5)
            .gradualMitigations()
            .withoutLastingMitigations();

    @Override
    public void rotation(RookPlayer player, Rotation rotation) {
        if (player.rotations().repeated()) {
            flagAndMitigate(player, MitigationLadder.MOVEMENT, "yaw " + rotation.yaw() + ", pitch " + rotation.pitch());
        }
    }
}
