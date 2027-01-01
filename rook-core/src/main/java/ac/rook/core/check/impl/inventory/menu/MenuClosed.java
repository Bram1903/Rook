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
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.ContainerSlotStateChanged;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.PlaceRecipe;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.RenameItem;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.SelectTrade;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.SetBeacon;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.inventory.MenuType;
import org.jspecify.annotations.Nullable;

public final class MenuClosed implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Menu", "Closed", "Used a menu that is not open")
            .alertAt(3, 10)
            .gradualMitigations()
            .withoutLastingMitigations()
            .withFamily();

    private static final int CRAFTER_SLOTS = 9; // CrafterMenu.SLOT_COUNT

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(
                Play.Serverbound.CONTAINER_SLOT_STATE_CHANGED,
                Play.Serverbound.PLACE_RECIPE,
                Play.Serverbound.RENAME_ITEM,
                Play.Serverbound.SELECT_TRADE,
                Play.Serverbound.SET_BEACON);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        String menu = missing(player.inventory(), packet);
        if (menu != null) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, menu);
        }
    }

    private static @Nullable String missing(Inventory inventory, ServerboundPacket packet) {
        return switch (packet) {
            case RenameItem _ -> missing(inventory, MenuType.ANVIL, "anvil");
            case SelectTrade _ -> missing(inventory, MenuType.MERCHANT, "merchant");
            case SetBeacon _ -> missing(inventory, MenuType.BEACON, "beacon");
            case ContainerSlotStateChanged change -> {
                boolean exists = change.slotId() >= 0 && change.slotId() < CRAFTER_SLOTS;
                yield exists && inventory.menus().mayHaveOpen(change.containerId())
                        ? missing(inventory, MenuType.CRAFTER_3X3, "crafter")
                        : "crafter slot " + change.slotId();
            }
            case PlaceRecipe recipe ->
                inventory.menus().mayHaveOpen(recipe.containerId()) || recipe.containerId() == 0
                        ? null
                        : "used the recipe book in inventory " + recipe.containerId();
            default -> null;
        };
    }

    private static @Nullable String missing(Inventory inventory, MenuType type, String name) {
        return inventory.menus().mayBeOpen(type) ? null : name;
    }
}
