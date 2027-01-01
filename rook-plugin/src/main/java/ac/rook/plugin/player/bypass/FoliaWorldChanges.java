/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.bypass;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

// Folia raises no PlayerChangedWorldEvent
public record FoliaWorldChanges(BypassPermissions bypass) implements Listener {

    @EventHandler
    public void onAdded(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof Player player) {
            bypass.refresh(player);
        }
    }
}
