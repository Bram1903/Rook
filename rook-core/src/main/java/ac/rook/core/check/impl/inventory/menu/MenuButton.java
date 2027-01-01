/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.menu;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.menu.OpenMenu;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.ContainerButtonClick;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.inventory.MenuType;

public final class MenuButton implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Menu", "Button", "Clicked a menu button that does not exist")
            .alertAt(3, 10)
            .gradualMitigations()
            .lastingMitigationsAt(5)
            .withFamily();

    private static final int ENCHANTMENTS = 3; // EnchantmentMenu.costs
    private static final int LECTERN_BUTTONS = 3; // LecternMenu.BUTTON_TAKE_BOOK
    private static final int FIRST_PAGE = 100; // LecternMenu.BUTTON_PAGE_JUMP_RANGE_START
    private static final int LAST_PAGE = Integer.MIN_VALUE + FIRST_PAGE - 2;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.CONTAINER_BUTTON_CLICK, Play.Serverbound.CONTAINER_CLICK);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (packet instanceof ContainerButtonClick click) {
            OpenMenu menu = player.inventory().menus().certain(click.containerId());
            if (menu != null && !hasButton(player, menu, click.buttonId())) {
                flagAndMitigate(player, MitigationLadder.INVENTORY, "button " + click.buttonId());
            }
        } else if (packet instanceof ContainerClick click) {
            OpenMenu menu = player.inventory().menus().certain(click.containerId());
            if (menu != null && menu.is(MenuType.LECTERN)) {
                flagAndMitigate(player, MitigationLadder.INVENTORY, "slot " + click.slot() + " of a lectern");
            }
        }
    }

    // the callers of MultiPlayerGameMode.handleInventoryButtonClick
    private static boolean hasButton(RookPlayer player, OpenMenu menu, int button) {
        if (menu.is(MenuType.ENCHANTMENT)) {
            return button >= 0 && button < ENCHANTMENTS;
        }
        if (menu.is(MenuType.LOOM) || menu.is(MenuType.STONECUTTER)) {
            return button >= 0;
        }
        return menu.is(MenuType.LECTERN) && hasLecternButton(player, button);
    }

    // before 1.21.5 a book's click event opens any page, written by hand
    private static boolean hasLecternButton(RookPlayer player, int button) {
        return player.user().protocol().isBefore(Release.V1_21_5)
                || button > 0 && button <= LECTERN_BUTTONS
                || button >= FIRST_PAGE
                || button <= LAST_PAGE;
    }
}
