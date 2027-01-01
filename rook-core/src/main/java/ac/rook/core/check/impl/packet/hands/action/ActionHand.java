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
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.jspecify.annotations.Nullable;

// Minecraft.startUseItem tries the main hand first, and nothing more once a block item placed its block or failed
public final class ActionHand implements PacketCheck<ServerboundPacket>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Action", "Hand", "Used their hands in the wrong order")
            .alertAt(3, 10)
            .gradualMitigations()
            .withoutLastingMitigations();

    private int mainHand;
    private int offHand;
    private boolean usedMainHand;
    private boolean useEnded;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.INTERACT, Play.Serverbound.USE_ITEM, Play.Serverbound.USE_ITEM_ON);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        switch (packet) {
            case UseItem use -> useItem(player, use);
            case UseItemOn use -> useItemOn(player, use);
            case Interact interact -> interact(player, interact);
            default -> {}
        }
    }

    // MultiPlayerGameMode.useItem sends the use of the main hand for any item, on cooldown too
    private void useItem(RookPlayer player, UseItem use) {
        if (InteractionHand.MAIN_HAND.equals(use.hand())) {
            usedMainHand = true;
        } else if (!usedMainHand && player.inventory().selected().minCount() > 0) {
            flagAndMitigate(player, MitigationLadder.ITEM_USE, "used the off hand before the main hand");
        }
        if (useEnded) {
            flagAndMitigate(player, MitigationLadder.ITEM_USE, "used another hand after clicking a block");
        }
    }

    private void useItemOn(RookPlayer player, UseItemOn use) {
        if (precedesMainHand(use.hand())) {
            flagAndMitigate(player, MitigationLadder.of(use));
        } else if (useEnded && InteractionHand.OFF_HAND.equals(use.hand())) {
            flagAndMitigate(player, MitigationLadder.PLACE, "used another hand after clicking a block");
        }
        useEnded = player.blockHits().newest().endsUse();
    }

    private void interact(RookPlayer player, Interact interact) {
        if (precedesMainHand(interact.hand())) {
            flagAndMitigate(player, MitigationLadder.of(interact));
        }
    }

    private boolean precedesMainHand(@Nullable InteractionHand hand) {
        if (InteractionHand.MAIN_HAND.equals(hand)) {
            mainHand++;
            return false;
        }
        if (InteractionHand.OFF_HAND.equals(hand)) {
            offHand++;
            return offHand > mainHand;
        }
        return false;
    }

    @Override
    public void tickEnd(RookPlayer player) {
        usedMainHand = false;
        mainHand = 0;
        offHand = 0;
        useEnded = false;
    }
}
