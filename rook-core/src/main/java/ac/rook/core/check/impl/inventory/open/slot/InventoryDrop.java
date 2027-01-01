/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.slot;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;
import org.jspecify.annotations.Nullable;

public final class InventoryDrop implements PacketCheck<PlayerAction> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Drop", "Dropped an item with an inventory open")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    public PacketTypes<PlayerAction> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, PlayerAction action) {
        String dropped = dropped(action.action());
        if (dropped != null && player.inventory().menus().open().isTrue()) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, dropped);
        }
    }

    private static @Nullable String dropped(PlayerAction.Action action) {
        if (PlayerAction.Action.DROP_ITEM.equals(action)) {
            return "dropped one item";
        }
        return PlayerAction.Action.DROP_ALL_ITEMS.equals(action) ? "dropped a stack" : null;
    }
}
