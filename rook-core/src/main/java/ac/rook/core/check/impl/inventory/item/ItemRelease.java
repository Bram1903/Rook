/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.item;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;

// Minecraft.handleKeybinds, MultiPlayerGameMode.releaseUsingItem
public final class ItemRelease implements PacketCheck<PlayerAction> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Item", "Release", "Released an item that was not in use")
            .alertAt(5, 10)
            .banAt(50)
            .gradualMitigations()
            .lastingMitigationsAt(5)
            .withFamily();

    @Override
    public PacketTypes<PlayerAction> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, PlayerAction action) {
        if (PlayerAction.Action.RELEASE_USE_ITEM.equals(action.action())
                && player.inventory().usingItem().releasedUnused()) {
            flagAndMitigate(player, MitigationLadder.ITEM_USE);
        }
    }
}
