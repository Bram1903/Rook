/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.listener.action;

import ac.rook.core.mitigation.recorded.ServerHit;
import ac.rook.plugin.mitigation.MitigatedPlayers;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

// records what the server made of a hit for both players, also where another plugin cancelled it
public final class HitListener implements Listener {

    private final MitigatedPlayers players;

    public HitListener(MitigatedPlayers players) {
        this.players = players;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        Entity target = event.getEntity();
        double strength = damager instanceof Player player && AttackDamageListener.attack(event.getCause())
                ? players.damageFactor(player, target)
                : 1.0;
        if (damager instanceof Player attacker) {
            players.record(attacker, ServerHit.TYPE, hit(true, target, strength, event));
        }
        if (target instanceof Player hurt) {
            players.record(hurt, ServerHit.TYPE, hit(false, damager, strength, event));
        }
    }

    private static ServerHit hit(boolean attacker, Entity other, double strength, EntityDamageByEntityEvent event) {
        return new ServerHit(attacker, other.getEntityId(), event.getFinalDamage(), strength, event.isCancelled());
    }
}
