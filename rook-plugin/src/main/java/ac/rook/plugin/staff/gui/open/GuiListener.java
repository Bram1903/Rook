/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.open;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

final class GuiListener implements Listener {

    private static final Set<ClickType> CLICKS =
            EnumSet.of(ClickType.LEFT, ClickType.RIGHT, ClickType.SHIFT_LEFT, ClickType.SHIFT_RIGHT);

    private final GuiRunner runner;

    GuiListener(GuiRunner runner) {
        this.runner = runner;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        gui(event.getView().getTopInventory()).ifPresent(gui -> {
            boolean cancelledBefore = event.isCancelled();
            event.setCancelled(true);
            if (!cancelledBefore && CLICKS.contains(event.getClick())) {
                gui.clicked(event.getRawSlot(), event.getClick());
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        gui(event.getView().getTopInventory()).ifPresent(_ -> event.setCancelled(true));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        gui(event.getInventory()).ifPresent(gui -> gui.session().closed(gui));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        runner.end(event.getPlayer());
    }

    private static Optional<OpenGui<?>> gui(Inventory inventory) {
        return inventory.getHolder(false) instanceof OpenGui<?> gui ? Optional.of(gui) : Optional.empty();
    }
}
