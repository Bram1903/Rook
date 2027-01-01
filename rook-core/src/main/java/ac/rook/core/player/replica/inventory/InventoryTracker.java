/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.core.player.replica.inventory.click.ClickTracker;
import ac.rook.core.player.replica.inventory.menu.MenuTracker;
import ac.rook.core.player.replica.inventory.menu.SlotUpdateTracker;
import ac.rook.core.player.replica.inventory.selection.DropTracker;
import ac.rook.core.player.replica.inventory.use.UsingItemTracker;
import ac.rook.core.player.replica.inventory.use.stack.UseTracker;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEquipment;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetContent;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetSlot;
import ac.rook.protocol.packet.play.clientbound.inventory.SetCursorItem;
import ac.rook.protocol.packet.play.clientbound.inventory.SetHeldSlot;
import ac.rook.protocol.packet.play.clientbound.inventory.SetPlayerInventory;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.ClientboundContainerClose;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.MerchantOffers;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.MountScreenOpen;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.OpenScreen;
import ac.rook.protocol.packet.play.clientbound.player.PlayerCombatKill;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.ServerboundContainerClose;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCreativeModeSlot;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.ContainerButtonClick;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.SelectTrade;
import ac.rook.protocol.world.item.ItemType;

import java.util.Set;

public final class InventoryTracker {

    private final RookPlayer player;
    private final Inventory inventory;
    private final MenuTracker menus;
    private final SlotUpdateTracker writes;
    private final ClickTracker clicks;
    private final UseTracker uses;
    private final DropTracker drops;
    private final UsingItemTracker usingItem;

    public InventoryTracker(RookPlayer player) {
        Inventory inventory = player.inventory();

        this.player = player;
        this.inventory = inventory;
        this.menus = new MenuTracker(player, inventory.menus(), inventory.menu());
        this.writes = new SlotUpdateTracker(inventory.menus(), inventory.menu(), inventory.selectedSlot());
        this.clicks = new ClickTracker(player, inventory, menus);
        this.uses = new UseTracker(player);
        this.drops = new DropTracker(inventory, player.ticks(), player.user().protocol());
        this.usingItem = new UsingItemTracker(player);
    }

    public void newPlayer(AfterContext context) {
        if (!context.cancelled()) {
            writes.newPlayer();
            menus.newPlayer();
            usingItem.newPlayer();
        }
    }

    public void updateUsingItem() {
        usingItem.updateUsingItem();
    }

    public void tickEnd() {
        drops.tickEnd();
        inventory.tickEnd();
        usingItem.tickEnd();
    }

    public void login(AfterContext context) {
        if (!context.cancelled()) {
            inventory.selectedSlot().login();
        }
    }

    public void openScreen(OpenScreen packet, AfterContext context) {
        menus.openScreen(packet, context);
    }

    public void merchantOffers(MerchantOffers packet, AfterContext context) {
        menus.merchantOffers(packet, context);
    }

    public void mountScreenOpen(MountScreenOpen packet, AfterContext context) {
        menus.mountScreenOpen(packet, context);
    }

    public void containerClose(ClientboundContainerClose packet, AfterContext context) {
        menus.containerClose(packet, context);
        usingItem.menuClosed();
    }

    public void playerCombatKill(PlayerCombatKill packet, AfterContext context) {
        menus.playerCombatKill(packet, context);
    }

    public void screenReplaced(AfterContext context) {
        menus.screenReplaced(context);
    }

    public void gameEvent(GameEvent packet, AfterContext context) {
        menus.gameEvent(packet, context);
    }

    public void containerSetSlot(ContainerSetSlot packet, AfterContext context) {
        writes.containerSetSlot(packet, context);
        usingItem.written();
    }

    public void containerSetContent(ContainerSetContent packet, AfterContext context) {
        writes.containerSetContent(packet, context);
        usingItem.written();
    }

    public void setCursorItem(SetCursorItem packet, AfterContext context) {
        writes.setCursorItem(packet, context);
    }

    public void setPlayerInventory(SetPlayerInventory packet, AfterContext context) {
        writes.setPlayerInventory(packet, context);
        usingItem.written();
    }

    public void setEquipment(SetEquipment packet, AfterContext context) {
        if (player.isOwn(packet.entityId(), context)) {
            writes.setEquipment(packet);
            usingItem.written();
        }
    }

    public void setSelectedSlot(SetHeldSlot packet, AfterContext context) {
        writes.setSelectedSlot(packet, context);
        usingItem.written();
    }

    public long pendingClicks() {
        return usingItem.pendingClicks();
    }

    public boolean clickInOrder() {
        return clicks.inOrder();
    }

    public boolean containerClick(ContainerClick packet) {
        boolean followed = clicks.containerClick(packet);
        usingItem.clicked();
        return followed;
    }

    public void containerButtonClick(ContainerButtonClick packet) {
        clicks.containerButtonClick(packet);
    }

    public void selectTrade(SelectTrade packet) {
        clicks.selectTrade(packet);
    }

    public void serverTickEnd() {
        clicks.serverTickEnd();
        usingItem.serverTickEnd();
    }

    public void containerClose(ServerboundContainerClose packet) {
        menus.containerClose(packet);
    }

    public void setCreativeModeSlot(SetCreativeModeSlot packet) {
        clicks.setCreativeModeSlot(packet);
        usingItem.clicked();
    }

    public void setCarriedItem(SetCarriedItem packet) {
        inventory.selectedSlot().sent(packet.slot());
        boolean endsUse = inventory.selectedSlot().differsOnServer();
        drops.setCarriedItem(packet);
        usingItem.setCarriedItem(endsUse);
    }

    public void ensureSlotSent() {
        inventory.selectedSlot().ensureSent();
    }

    public void useItem(UseItem packet) {
        uses.startUseItem(packet);
        usingItem.useItem(packet);
        inventory.cooldowns().used(inventory.itemInHand(packet.hand()));
        uses.useItem(packet);
    }

    public void useBucket(UseItem packet, Set<ItemType> mayLeave) {
        uses.useBucket(packet, mayLeave);
    }

    public void useItemOn(UseItemOn packet) {
        usingItem.useItemOn(packet);
        uses.useItemOn(packet);
    }

    public void interact(Interact packet) {
        TrackedEntity target = player.entities().entityOrRemoving(packet.entityId());
        if (target != null) {
            uses.interact(packet, target);
        }
    }

    public void setEntityData(SetEntityData packet, AfterContext context) {
        usingItem.setEntityData(packet, context);
    }

    public void entityEvent(EntityEvent packet, AfterContext context) {
        if (usingItem.completes(packet, context)) {
            player.queueToPrePing(() -> uses.completeUsingItem(inventory.usingItem()));
            usingItem.completeUsingItem();
        }
    }

    public void playerAction(PlayerAction packet) {
        if (PlayerAction.Action.RELEASE_USE_ITEM.equals(packet.action())) {
            usingItem.releaseUseItem();
            uses.releaseUseItem();
            return;
        }
        if (PlayerActions.drops(packet.action())) {
            usingItem.drop(PlayerAction.Action.DROP_ALL_ITEMS.equals(packet.action()));
        }
        drops.drop(packet);
    }
}
