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
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.Punch;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.component.DataComponentType;

// Minecraft.handleKeybinds drops every click while LocalPlayer.isUsingItem
public final class ItemBusy implements PacketCheck<ServerboundPacket>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Item", "Busy", "Attacked or interacted while using an item")
            .alertAt(5, 10)
            .banAt(50)
            .gradualMitigations()
            .lastingMitigationsAt(5)
            .withFamily();

    private boolean swung;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketGroups.EVERY;
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        int emptySwings = player.tickOrder().emptySwings().count();
        ActionType action = ActionType.of(packet);
        boolean swings = action == ActionType.NONE && emptySwings > 0;
        UsingItem usingItem = player.inventory().usingItem();
        if (!swings && !byKey(action)) {
            return;
        }
        if (!usingItem.certainlyUsing() || usingItem.mayHaveReleased()) {
            endUseOnServer(player, packet, action);
            return;
        }
        if (swings) {
            swung |= packet instanceof Punch || !mayThrow(player);
        } else {
            flagAndMitigate(
                    player,
                    MitigationLadder.of(packet),
                    packet.type().identifier().path());
        }
    }

    // a client that attacks or gets to its off hand uses nothing in its main hand. A use the server still has ends
    // there
    private static void endUseOnServer(RookPlayer player, ServerboundPacket packet, ActionType action) {
        UsingItem usingItem = player.inventory().usingItem();
        boolean pastMainHand = clicksWithOffHand(packet) && !usingItem.mayUse(InteractionHand.OFF_HAND);
        if ((action.attacks() || pastMainHand)
                && usingItem.startedOnServer()
                && player.simulation().config().preventNoSlow()) {
            usingItem.endedOnServer();
            player.mitigations().endItemUse(INFO);
        }
    }

    private static boolean clicksWithOffHand(ServerboundPacket packet) {
        return switch (packet) {
            case UseItemOn click -> InteractionHand.OFF_HAND.equals(click.hand());
            case Interact interact -> InteractionHand.OFF_HAND.equals(interact.hand());
            default -> false;
        };
    }

    // a swing is an item thrown out of a screen until the tick had no screen
    @Override
    public void tickEnd(RookPlayer player) {
        if (swung && player.tickOrder().emptySwings().count() > 0) {
            flag(player, "swing");
        }
        swung = false;
    }

    private static boolean byKey(ActionType action) {
        return action.attacks()
                || action.uses()
                || action == ActionType.PICK
                || action == ActionType.START_BREAK
                || action == ActionType.CONTINUE_BREAK;
    }

    // BundleItem.onUseTick, which swings for each item it throws
    private static boolean mayThrow(RookPlayer player) {
        return mayBeBundle(player.inventory().selected())
                || mayBeBundle(player.inventory().offHand());
    }

    private static boolean mayBeBundle(SlotContents held) {
        return held.any(stack -> stack.has(DataComponentType.BUNDLE_CONTENTS));
    }
}
