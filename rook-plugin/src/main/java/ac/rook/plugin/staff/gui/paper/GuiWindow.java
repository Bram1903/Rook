/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.paper;

import ac.rook.plugin.staff.gui.view.slot.Icon;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public interface GuiWindow {

    Inventory create(InventoryHolder gui, int size, Component title);

    void paint(Inventory inventory, int slot, Icon icon);

    // returns false where another plugin cancelled it
    boolean open(Player viewer, Inventory inventory);

    void close(Player viewer);

    boolean onViewerThread(Player viewer);
}
