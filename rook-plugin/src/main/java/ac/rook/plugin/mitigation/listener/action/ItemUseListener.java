/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.listener.action;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.plugin.mitigation.MitigatedPlayers;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;

public final class ItemUseListener implements Listener {

    private final MitigatedPlayers players;

    public ItemUseListener(MitigatedPlayers players) {
        this.players = players;
    }

    // Bukkit calls the event of a use in the air already cancelled, since it has no block
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction().isRightClick()
                && event.useItemInHand() != Event.Result.DENY
                && players.stops(event, event.getPlayer(), MitigationType.ITEM_USE)) {
            event.setUseItemInHand(Event.Result.DENY);
        }
    }
}
