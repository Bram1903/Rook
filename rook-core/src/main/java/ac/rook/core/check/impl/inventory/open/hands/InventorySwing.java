/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.hands;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;

public final class InventorySwing implements TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Swing", "Swung with an inventory open")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    public void tickEnd(RookPlayer player) {
        if (player.tickOrder().emptySwings().underScreen() == 0
                || player.inventory().usingItem().mayThrow()) {
            return;
        }
        flagAndMitigate(player, MitigationLadder.INVENTORY, MitigationLadder.ATTACK, "");
    }
}
