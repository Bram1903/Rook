/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.selection;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

// LocalPlayer.drop, which takes the item out before the packet goes. From 26.3 MultiPlayerGameMode.dropItem sends the
// selected slot first, before it a hotbar key of the same tick may have moved the selection unsent
public final class DropTracker {

    private final Inventory inventory;
    private final InventoryMenu menu;
    private final SplitState<Integer> selectedSlot;
    private final ClientTicks ticks;
    private final boolean sendsSlotFirst;
    private final RecentDrops recent = new RecentDrops();

    public DropTracker(Inventory inventory, ClientTicks ticks, Protocol protocol) {
        this.inventory = inventory;
        this.menu = inventory.menu();
        this.selectedSlot = inventory.selectedSlot().state();
        this.ticks = ticks;
        this.sendsSlotFirst = protocol.isAtLeast(Release.V26_3);
    }

    // MultiPlayerGameMode.ensureHasSentCarriedItem sends the slot Minecraft.handleKeybinds or a scroll selected
    public void setCarriedItem(SetCarriedItem packet) {
        int slot = packet.slot();
        if (!InventoryIndex.isHotbarSlot(slot)) {
            return;
        }
        inventory.selectedSlot().selectByClient(slot);
        int drops = recent.count(ticks.count());
        for (int drop = 0; drop < drops; drop++) {
            take(menu.hotbar(slot), recent.all());
        }
        recent.from(null);
    }

    public void drop(PlayerAction packet) {
        boolean all = PlayerAction.Action.DROP_ALL_ITEMS.equals(packet.action());
        if (!all && !PlayerAction.Action.DROP_ITEM.equals(packet.action())) {
            return;
        }
        Slot certain = certainSlot();
        for (int index = 0; index < selectedSlot.possibleCount(); index++) {
            take(menu.hotbar(selectedSlot.possible(index)), all);
        }
        if (!sendsSlotFirst) {
            recent.add(all, ticks.count());
            recent.from(certain);
        } else if (certain != null) {
            certain.confirmTaken();
        }
    }

    public void tickEnd() {
        recent.tickEnd(ticks.count());
    }

    private @Nullable Slot certainSlot() {
        if (selectedSlot.possibleCount() != 1) {
            return null;
        }
        Slot slot = menu.hotbar(selectedSlot.possible(0));
        return slot.certain() != null || recent.onlyChanged(slot) ? slot : null;
    }

    private static void take(Slot slot, boolean all) {
        if (all) {
            slot.takeAll();
        } else {
            slot.takeOne();
        }
    }
}
