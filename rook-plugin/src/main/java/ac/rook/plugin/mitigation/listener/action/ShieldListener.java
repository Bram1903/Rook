/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.listener.action;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.plugin.mitigation.MitigatedPlayers;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

// BlocksAttacks.disable, as the hit of an axe does
public final class ShieldListener implements Listener {

    private static final int DISABLED_TICKS = 100;
    private static final float VOLUME = 0.8F;

    private final Plugin plugin;
    private final MitigatedPlayers players;

    public ShieldListener(Plugin plugin, MitigatedPlayers players) {
        this.plugin = plugin;
        this.players = players;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player hurt
                && event.getDamager() instanceof Player
                && AttackDamageListener.attack(event.getCause())
                && blocked(event)
                && players.stops(event, hurt, MitigationType.SHIELD)) {
            ItemStack shield = hurt.getActiveItem();
            hurt.getScheduler().run(plugin, _ -> disable(hurt, shield), null); // the server still handles the block
        }
    }

    @SuppressWarnings("deprecation") // the only way to read it
    private static boolean blocked(EntityDamageByEntityEvent event) {
        return event.getDamage(DamageModifier.BLOCKING) < 0.0;
    }

    private static void disable(Player player, ItemStack shield) {
        player.setCooldown(shield, DISABLED_TICKS);
        player.clearActiveItem();
        player.getWorld().playSound(player, Sound.ITEM_SHIELD_BREAK, VOLUME, 1.0F);
    }
}
