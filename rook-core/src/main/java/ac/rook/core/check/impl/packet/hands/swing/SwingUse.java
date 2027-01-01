/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.swing;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.check.type.PongCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.inventory.use.UsableItems;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.play.serverbound.action.item.Swing;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.jspecify.annotations.Nullable;

// Minecraft.startUseItem swings at once for an item whose use succeeds, up to 26.2
public final class SwingUse implements PacketCheck<ServerboundPacket>, PongCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Swing", "Use", "Threw an item without swinging")
            .alertAt(3, 10)
            .gradualMitigations()
            .withoutLastingMitigations();

    private @Nullable InteractionHand due;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketGroups.GAME_THREAD;
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (due != null && !(packet instanceof Swing swing && due.equals(swing.hand()))) {
            flagAndMitigate(
                    player,
                    MitigationLadder.ITEM_USE,
                    packet.type().identifier().path() + " instead of a swing after throwing");
        }
        due = packet instanceof UseItem use && swings(player, use.hand()) ? use.hand() : null;
    }

    @Override
    public void pong(RookPlayer player, Pong packet) {
        packet(player, packet);
    }

    private static boolean swings(RookPlayer player, InteractionHand hand) {
        Inventory inventory = player.inventory();
        SlotContents used = inventory.itemInHand(hand);
        return player.user().protocol().isBefore(Release.V26_3)
                && player.gameMode().is(GameMode.SPECTATOR).isFalse()
                && UsableItems.certainlyThrown(used)
                && inventory.cooldowns().usedOnCooldown().isFalse();
    }
}
