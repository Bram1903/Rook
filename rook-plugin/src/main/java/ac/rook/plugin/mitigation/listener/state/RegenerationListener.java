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
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.event.entity.EntityExhaustionEvent.ExhaustionReason;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;

public final class RegenerationListener implements Listener {

    private final MitigatedPlayers players;

    public RegenerationListener(MitigatedPlayers players) {
        this.players = players;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEntityRegainHealth(EntityRegainHealthEvent event) {
        if (natural(event.getRegainReason())) {
            players.cancelWhileActive(event, event.getEntity(), MitigationType.REGENERATION);
        }
    }

    // FoodData.tick pays for a heal with food, also for one that was cancelled
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEntityExhaustion(EntityExhaustionEvent event) {
        if (event.getExhaustionReason() == ExhaustionReason.REGEN) {
            players.cancelWhileActive(event, event.getEntity(), MitigationType.REGENERATION);
        }
    }

    private static boolean natural(RegainReason reason) {
        return reason == RegainReason.SATIATED || reason == RegainReason.REGEN;
    }
}
