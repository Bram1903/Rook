/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.hands;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.type.PacketTypes;
import org.jspecify.annotations.Nullable;

public final class InventoryUse implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Use", "Used an item with an inventory open")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION, Play.Serverbound.USE_ITEM, Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        String use = use(packet);
        if (use != null && player.inventory().menus().open().isTrue()) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, MitigationLadder.of(packet), use);
        }
    }

    private static @Nullable String use(ServerboundPacket packet) {
        return switch (packet) {
            case UseItem _ -> "used an item";
            case UseItemOn _ -> "used an item on a block";
            case PlayerAction action
            when PlayerAction.Action.RELEASE_USE_ITEM.equals(action.action()) -> "released an item";
            default -> null;
        };
    }
}
