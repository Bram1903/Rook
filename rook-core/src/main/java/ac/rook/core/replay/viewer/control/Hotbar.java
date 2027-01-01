/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.control;

import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetContent;
import ac.rook.protocol.packet.play.clientbound.inventory.SetHeldSlot;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Hotbar {

    private static final int HOTBAR_BELOW = InventoryIndex.ITEMS_SIZE - InventoryIndex.HOTBAR_SIZE;

    private final RookProtocol rookProtocol;
    private final GameData data;
    private final Map<Control, Text> names;

    public Hotbar(RookProtocol rookProtocol, GameData data, Map<Control, Text> names) {
        this.rookProtocol = rookProtocol;
        this.data = data;
        this.names = names;
    }

    boolean has(Control control) {
        return names.containsKey(control);
    }

    public List<ClientboundPacket> packets() {
        SetHeldSlot selected = rookProtocol.packet(Play.Clientbound.SET_HELD_SLOT);
        selected.slot(Control.PAUSE.slot());
        return List.of(items(), selected);
    }

    public ClientboundPacket items() {
        List<ItemStack> items =
                new ArrayList<>(Collections.nCopies(data.inventoryMenuLayout().size(), ItemStack.EMPTY));
        for (Control control : names.keySet()) {
            items.set(data.inventoryMenuLayout().menuSlot(control.slot()), item(control));
        }
        ContainerSetContent content = rookProtocol.packet(Play.Clientbound.CONTAINER_SET_CONTENT);
        content.containerId(InventoryMenu.CONTAINER_ID);
        content.items(items);
        content.carriedItem(ItemStack.EMPTY);
        return content;
    }

    // as they stand below the slots of a container: the main inventory, then the hotbar
    public List<ItemStack> inventory() {
        List<ItemStack> items = new ArrayList<>(Collections.nCopies(InventoryIndex.ITEMS_SIZE, ItemStack.EMPTY));
        for (Control control : names.keySet()) {
            items.set(HOTBAR_BELOW + control.slot(), item(control));
        }
        return items;
    }

    private ItemStack item(Control control) {
        Text name = Objects.requireNonNull(names.get(control));
        return Objects.requireNonNull(data.itemStack(control.item(), 1))
                .with(DataComponentType.CUSTOM_NAME, name.withItalic(false));
    }
}
