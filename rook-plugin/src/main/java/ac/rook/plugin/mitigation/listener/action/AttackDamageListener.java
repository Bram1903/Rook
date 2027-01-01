/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.listener.action;

import ac.rook.plugin.mitigation.MitigatedPlayers;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.jspecify.annotations.Nullable;

public final class AttackDamageListener implements Listener {

    private final MitigatedPlayers players;

    public AttackDamageListener(MitigatedPlayers players) {
        this.players = players;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        Player attacker = attacker(event);
        if (attacker == null) {
            return;
        }
        double factor = players.damageFactor(attacker, event.getEntity());
        if (factor != 1.0) {
            event.setDamage(event.getDamage() * factor);
        }
    }

    // EndCrystal.hurtServer explodes for who hit it, who is hurt by it in full
    private static @Nullable Player attacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player attacker) {
            return attack(event.getCause()) ? attacker : null;
        }
        return event.getDamager() instanceof EnderCrystal
                        && event.getDamageSource().getCausingEntity() instanceof Player attacker
                        && !attacker.equals(event.getEntity())
                ? attacker
                : null;
    }

    static boolean attack(DamageCause cause) {
        return cause == DamageCause.ENTITY_ATTACK || cause == DamageCause.ENTITY_SWEEP_ATTACK;
    }
}
