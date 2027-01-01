/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.listener.state;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.plugin.mitigation.MitigatedPlayers;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;

public final class GlideListener implements Listener {

    private final MitigatedPlayers players;

    public GlideListener(MitigatedPlayers players) {
        this.players = players;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEntityToggleGlide(EntityToggleGlideEvent event) {
        if (event.isGliding()) {
            players.cancelWhileActive(event, event.getEntity(), MitigationType.GLIDE);
        }
    }
}
