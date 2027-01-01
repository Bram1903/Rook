/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.movement;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.RotationCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.rotation.SentRotations;
import ac.rook.protocol.geometry.direction.Rotation;

public final class InventoryRotate implements RotationCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Rotate", "Rotated with an inventory open")
            .alertAt(5, 10)
            .banAt(20);

    @Override
    public void rotation(RookPlayer player, Rotation rotation) {
        SentRotations rotations = player.rotations();
        // LocalPlayer.sendPosition leaves out how far it rotated ahead of the menu, with the camera on another entity.
        // LocalPlayer.tick sends nothing until the level has loaded
        boolean unsent = player.trackers().simulation().movedUnseen()
                || player.clientLoad().loadedThisTick();
        boolean rotatedByBed = player.trackers().simulation().mayBeAsleep() && rotation.pitch() == 0.0F;
        if (player.inventory().menus().stayedOpen() && rotations.rotatedByMouse() && !unsent && !rotatedByBed) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, rotations.details());
        }
    }
}
