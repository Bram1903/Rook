/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.inventory.click.stack.ClickedStack;
import ac.rook.core.player.replica.inventory.click.stack.CraftingRemainders;
import ac.rook.core.player.replica.inventory.click.stack.MovedStacks;
import ac.rook.core.player.replica.inventory.menu.MenuTracker;
import ac.rook.core.player.replica.inventory.menu.OpenMenu;
import ac.rook.core.player.replica.inventory.slot.ContainerSlots;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCreativeModeSlot;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.ContainerButtonClick;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.SelectTrade;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.inventory.MenuType;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ClickTracker {

    private static final int TRADE_TICKS = 10; // more than the server needs to run a trade and send its slots

    private final RookPlayer player;
    private final Inventory inventory;
    private final MenuTracker menus;
    private final Drag drag = new Drag();
    private @Nullable OpenMenu traded;
    private int ticksToTraded;

    @Getter
    private boolean inOrder = true;

    public ClickTracker(RookPlayer player, Inventory inventory, MenuTracker menus) {
        this.player = player;
        this.inventory = inventory;
        this.menus = menus;
    }

    // false where the client has to be sent its inventory again: the click left more possible stacks in a slot than are
    // followed, the server leaves it alone, or it does not name what it did
    public boolean containerClick(ContainerClick packet) {
        if (ScreenClick.sendable(packet).isFalse()) {
            return true;
        }
        inOrder = player.mayBeCreative() || drag.mayBeNext(packet);
        if (!inOrder) {
            drag.end();
            return false;
        }
        boolean ofPlayer = packet.containerId() == InventoryMenu.CONTAINER_ID;
        OpenMenu open = ofPlayer ? null : inventory.menus().menu(packet.containerId());
        if (open == null && !ofPlayer) {
            return true;
        }
        ContainerSlots menu = open == null ? inventory.menu() : open;
        menu.stateId().clicked(menu, packet.stateId());
        SlotClick click = new SlotClick(inventory.menu(), menu, packet, player.mayBeCreative());
        ClickOutcome outcome = new ClickOutcome(click, menu);
        if (Drag.step(packet) == Drag.NONE) {
            outcome.click();
        } else if (!player.mayBeCreative()) {
            outcome.drag(packet, drag);
        }
        drag.follow(packet, click);
        boolean openOnServer = inventory.menus().openOnServer(packet.containerId());
        boolean contradicted = outcome.contradicts(packet, menu);
        boolean followed = contradicted || outcome.complete() || follow(packet, menu, open, click);
        outcome.apply();
        inventory.menus().clicked(open);
        menus.clicked();
        return followed && !contradicted && openOnServer;
    }

    private boolean follow(ContainerClick packet, ContainerSlots menu, @Nullable OpenMenu open, SlotClick click) {
        BundleTransfer transfer = BundleTransfer.of(click, packet, menu);
        List<ClickedStack> stacks = stacks(packet, menu, open, click, transfer);
        boolean followed = transfer.complete();
        for (int index = 0; index < stacks.size(); index++) {
            stacks.get(index).apply();
            followed &= stacks.get(index).followed();
        }
        return followed;
    }

    // MultiPlayerGameMode.handleCreativeModeItemAdd, a slot below 0 is a drop
    public void setCreativeModeSlot(SetCreativeModeSlot packet) {
        Slot slot = packet.slot() < 0 ? null : inventory.menu().slot(packet.slot());
        if (slot != null && player.mayBeCreative()) {
            slot.setByClient(packet.item());
        }
    }

    // LoomScreen, StonecutterScreen and LecternMenu apply AbstractContainerMenu.clickMenuButton before they send it
    public void containerButtonClick(ContainerButtonClick packet) {
        OpenMenu open = inventory.menus().menu(packet.containerId());
        for (int number = 0; open != null && number < open.size(); number++) {
            if (open.isContainerSlot(number)) {
                open.slot(number).predict();
            }
        }
    }

    // MerchantMenu.tryMoveItems, which MerchantScreen.postButtonClick calls before the packet goes
    public void selectTrade(SelectTrade packet) {
        OpenMenu open = inventory.menus().newest();
        if (open == null || !open.is(MenuType.MERCHANT)) {
            return;
        }
        for (int number = 0; number < open.size(); number++) {
            Slot slot = open.slot(number);
            if (slot != null && (open.isContainerSlot(number) || open.trades(slot))) {
                slot.trade();
            }
        }
        traded = open;
        ticksToTraded = TRADE_TICKS;
    }

    // AbstractContainerMenu.broadcastChanges sends each slot the trade changed, and no other
    public void serverTickEnd() {
        OpenMenu menu = traded;
        if (menu != null && --ticksToTraded == 0) {
            player.queueToPostPing(() -> endTrade(menu));
        }
    }

    private void endTrade(OpenMenu menu) {
        if (ticksToTraded > 0) {
            return;
        }
        traded = null;
        for (int number = 0; number < menu.size(); number++) {
            Slot slot = menu.slot(number);
            if (slot != null) {
                slot.endTrade();
            }
        }
    }

    private List<ClickedStack> stacks(
            ContainerClick packet,
            ContainerSlots menu,
            @Nullable OpenMenu open,
            SlotClick click,
            BundleTransfer transfer) {
        Slot offHand = swapsOffHand(packet, open) ? inventory.menu().offHand() : null;
        List<ItemStack> transferred = transfer.stacks();
        CraftingRemainders.include(packet, menu, open, player.user().data(), transferred);
        MovedStacks before = new MovedStacks(click.clicked(), menu.carried(), click.swapped());
        Map<Integer, HashedStack> changed = packet.changedSlots();
        List<ClickedStack> stacks = new ArrayList<>(changed.size() + 2);
        changed.forEach((number, sent) -> {
            Slot slot = menu.slot(number);
            if (slot != null && click.mayBecome(number, slot, sent)) {
                stacks.add(ClickedStack.of(slot, sent, before, transferred));
            }
        });
        if (click.mayCarry(packet.carriedItem())) {
            stacks.add(ClickedStack.of(menu.carried(), packet.carriedItem(), before, transferred));
        }
        Slot clicked = menu.slot(packet.slot());
        if (offHand != null && clicked != null && changed.containsKey(packet.slot())) {
            stacks.add(ClickedStack.moved(offHand, clicked));
        }
        return stacks;
    }

    // AbstractContainerMenu.doClick with button 40, where only the player's own menu shows the off hand
    private static boolean swapsOffHand(ContainerClick packet, @Nullable OpenMenu open) {
        return open != null
                && ContainerInput.SWAP.equals(packet.containerInput())
                && packet.button() == InventoryIndex.OFF_HAND;
    }
}
