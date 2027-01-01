/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.screen;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickOrderCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.client.tick.order.OrderViolation;
import ac.rook.protocol.packet.ServerboundPacket;

public final class InventoryOrder implements TickOrderCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Order", "Used the inventory after an attack or item use")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    public OrderViolation orderViolation() {
        return OrderViolation.INVENTORY_ORDER;
    }

    @Override
    public MitigationLadder ladder(ServerboundPacket packet) {
        return MitigationLadder.INVENTORY;
    }
}
