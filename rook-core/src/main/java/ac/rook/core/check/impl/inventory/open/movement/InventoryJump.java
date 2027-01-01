/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.movement;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.input.HeldKeys;
import ac.rook.protocol.world.entity.player.input.Input;

public final class InventoryJump implements TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Jump", "Jumped with an inventory open")
            .alertAt(3, 10)
            .banAt(15)
            .withFamily();

    // LocalPlayer.canAutoJump: an auto jump holds the key for one tick, which may be the first with the screen open
    private static final int AUTO_JUMP_TICKS = 1;

    private int openTicks;
    private boolean jumped;
    private int level;

    @Override
    public void tickEnd(RookPlayer player) {
        openTicks = player.inventory().menus().open().isTrue() ? openTicks + 1 : 0;
        boolean jumps =
                openTicks > AUTO_JUMP_TICKS && player.keys().down(Input::jump).isTrue() && HeldKeys.certain(player);
        if (jumps && !jumped) {
            level = flag(player);
        }
        jumped = jumps;
        if (!jumps) {
            return;
        }
        MitigationLadder.INVENTORY.climb(player, level);
    }
}
