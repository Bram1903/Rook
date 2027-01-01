/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.action;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.type.PacketTypes;

// Minecraft.startUseItem sends a use on the block of the tick's one pick before it uses the item
public final class ActionBlock implements PacketCheck<ServerboundPacket>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Action", "Block", "Used an item without clicking the block first")
            .alertAt(3, 10)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private boolean clicked;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketGroups.ACTIONS;
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        ActionType action = ActionType.of(packet);
        clicked |= action == ActionType.PLACE || action == ActionType.INTERACT;
    }

    @Override
    public void tickEnd(RookPlayer player) {
        if (!clicked && player.blockHits().usedAtBlock()) {
            flagAndMitigate(player, MitigationLadder.ITEM_USE, "");
        }
        clicked = false;
    }
}
