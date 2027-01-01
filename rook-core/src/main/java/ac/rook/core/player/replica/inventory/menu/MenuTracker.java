/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.menu;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.ClientboundContainerClose;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.MerchantOffers;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.MountScreenOpen;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.OpenScreen;
import ac.rook.protocol.packet.play.clientbound.player.PlayerCombatKill;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.packet.play.serverbound.inventory.ServerboundContainerClose;
import ac.rook.protocol.world.inventory.MenuLayout;
import ac.rook.protocol.world.inventory.MenuType;

// reads which menu the client has open and whether its screen is: opened by the server, closed by either side, and
// closed with no packet where the client makes a new LocalPlayer or puts up its death screen
public final class MenuTracker {

    private final RookPlayer player;
    private final Menus menus;
    private final InventoryMenu inventory;
    private boolean closedThisTick;

    public MenuTracker(RookPlayer player, Menus menus, InventoryMenu inventory) {
        this.player = player;
        this.menus = menus;
        this.inventory = inventory;
    }

    // ClientPacketListener.handleOpenScreen: MenuScreens.create opens nothing for a type with no screen
    public void openScreen(OpenScreen packet, AfterContext context) {
        MenuType type = packet.menuType();
        MenuLayout layout = type == null ? null : player.user().data().menuLayout(type);
        if (!context.cancelled() && layout != null) {
            menus.opened(new OpenMenu(
                    player.transactions(), inventory, packet.containerId(), context.nanos(), type, layout));
        }
    }

    // handleMerchantOffers
    public void merchantOffers(MerchantOffers packet, AfterContext context) {
        OpenMenu open = menus.menu(packet.containerId());
        if (!context.cancelled() && open != null && open.is(MenuType.MERCHANT)) {
            open.offers(packet.offers());
        }
    }

    // handleMountScreenOpen opens a menu only for an entity the client has
    public void mountScreenOpen(MountScreenOpen packet, AfterContext context) {
        if (!context.cancelled() && player.entities().entity(packet.entityId()) != null) {
            menus.opened(
                    new OpenMenu(player.transactions(), inventory, packet.containerId(), context.nanos(), null, null));
        }
    }

    // handleContainerClose: LocalPlayer.clientSideCloseContainer closes whatever screen is open, whatever the id, and
    // the client may then open its own inventory with no packet
    public void containerClose(ClientboundContainerClose packet, AfterContext context) {
        if (!context.cancelled()) {
            menus.closed();
        }
    }

    // LocalPlayer.closeContainer. Minecraft.handleKeybinds opens the inventory with no packet, in the next tick at the
    // earliest
    public void containerClose(ServerboundContainerClose packet) {
        menus.closedByClient(packet.containerId());
        if (!closedThisTick) {
            closedThisTick = true;
            player.queueToTickEnd(1, this::mayReopen);
        }
    }

    public void clicked() {
        closedThisTick = false;
    }

    // handlePlayerCombatKill puts up the death screen in place of any other, or respawns the player
    public void playerCombatKill(PlayerCombatKill packet, AfterContext context) {
        if (player.isOwn(packet.playerId(), context)) {
            menus.screenReplaced();
        }
    }

    // handleOpenBook, handleOpenSignEditor, handleShowDialog, handleClearDialog and handleResourcePackPush
    public void screenReplaced(AfterContext context) {
        if (!context.cancelled()) {
            menus.screenReplaced();
        }
    }

    // handleGameEvent: WinScreen and the demo's screens
    public void gameEvent(GameEvent packet, AfterContext context) {
        GameEvent.Type event = packet.event();
        if (GameEvent.Type.WIN_GAME.equals(event) || GameEvent.Type.DEMO_EVENT.equals(event)) {
            screenReplaced(context);
        }
    }

    // handleLogin and handleRespawn make a new LocalPlayer, whose menu is its own, under a screen that waits for the
    // level. handleRespawn first closes a menu the server opened, with a packet
    public void newPlayer() {
        menus.closed();
    }

    private void mayReopen() {
        if (closedThisTick) {
            closedThisTick = false;
            menus.mayReopen();
        }
    }
}
