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
import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.type.PacketTypes;

// Minecraft.startUseItem clicks the entity or block of the tick's one pick before it uses the item
public final class ActionUse implements PacketCheck<ServerboundPacket>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Action", "Use", "Used an item instead of clicking the target")
            .alertAt(3, 10)
            .gradualMitigations()
            .withoutLastingMitigations();

    private boolean clicked;
    private boolean usedFirst;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketGroups.ACTIONS;
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        switch (ActionType.of(packet)) {
            case USE -> use(player);
            case INTERACT -> click(player, MitigationLadder.INTERACT);
            case PLACE -> {
                if (player.blockHits().newest().ignoredEntity()) {
                    clicked = true;
                } else {
                    click(player, MitigationLadder.PLACE);
                }
            }
            default -> {}
        }
    }

    private void use(RookPlayer player) {
        if (clicked) {
            return;
        }
        usedFirst = true;
        EntityHit attacked = player.attacks().newest();
        if (attacked != null && attacked.clickable()) {
            flagAndMitigate(
                    player, MitigationLadder.ITEM_USE, "should have interacted with entity " + attacked.targetId());
        }
    }

    private void click(RookPlayer player, MitigationLadder ladder) {
        if (usedFirst) {
            flagAndMitigate(player, ladder, "used the item before interacting");
        }
        clicked = true;
    }

    @Override
    public void tickEnd(RookPlayer player) {
        clicked = false;
        usedFirst = false;
    }
}
