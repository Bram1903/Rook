/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.teleport;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.RotationCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.teleport.Teleport;
import ac.rook.protocol.geometry.direction.Rotation;

public final class TeleportRotation implements RotationCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Teleport", "Rotation", "Accepted a teleport with the wrong rotation")
            .alertAt(1, 5)
            .banAt(20);

    @Override
    public void rotation(RookPlayer player, Rotation rotation) {
        Teleport teleport = player.teleports().acknowledging();
        if (teleport == null
                || !player.vehicle().riding().isFalse()
                || teleport.serverRotation().matches(rotation)) {
            return;
        }
        Rotation set = teleport.rotation();
        String details =
                "sent " + rotation.yaw() + " " + rotation.pitch() + ", expected " + set.yaw() + " " + set.pitch();
        flagAndMitigate(player, MitigationLadder.MOVEMENT, MitigationLadder.ATTACK, details);
    }
}
