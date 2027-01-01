/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.listener.state;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.plugin.mitigation.MitigatedPlayers;
import io.papermc.paper.event.player.PlayerTradeEvent;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.TradeSelectEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

public final class InventoryListener implements Listener {

    private final MitigatedPlayers players;

    public InventoryListener(MitigatedPlayers players) {
        this.players = players;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        cancelWhileMitigated(event, event.getWhoClicked());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        cancelWhileMitigated(event, event.getWhoClicked());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onTradeSelect(TradeSelectEvent event) {
        cancelWhileMitigated(event, event.getWhoClicked());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerTrade(PlayerTradeEvent event) {
        cancelWhileMitigated(event, event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerSwapHandItems(PlayerSwapHandItemsEvent event) {
        cancelWhileMitigated(event, event.getPlayer());
    }

    private <E extends Event & Cancellable> void cancelWhileMitigated(E event, HumanEntity human) {
        players.cancelWhileActive(event, human, MitigationType.INVENTORY_CLICK);
    }
}
