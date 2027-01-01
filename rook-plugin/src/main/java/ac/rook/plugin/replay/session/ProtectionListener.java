/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.session;

import ac.rook.plugin.staff.gui.open.GuiRunner;
import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import org.bukkit.entity.Entity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jspecify.annotations.Nullable;

final class ProtectionListener implements Listener {

    private final ViewerProtection viewerProtection;

    public ProtectionListener(ViewerProtection viewerProtection) {
        this.viewerProtection = viewerProtection;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamage(EntityDamageEvent event) {
        cancelFor(event.getEntity(), event);
        if (event instanceof EntityDamageByEntityEvent byEntity) {
            cancelFor(byEntity.getDamager(), event);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onProjectileHit(ProjectileHitEvent event) {
        cancelFor(event.getHitEntity(), event);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onTarget(EntityTargetLivingEntityEvent event) {
        cancelFor(event.getTarget(), event);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        cancelFor(event.getEntity(), event);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPickup(EntityPickupItemEvent event) {
        cancelFor(event.getEntity(), event);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPickupExperience(PlayerPickupExperienceEvent event) {
        cancelFor(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (!GuiRunner.isGui(event.getInventory())) {
            cancelFor(event.getPlayer(), event);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        viewerProtection.hideAllFrom(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        viewerProtection.end(event.getPlayer());
    }

    private void cancelFor(@Nullable Entity entity, Cancellable event) {
        if (entity != null && viewerProtection.covers(entity)) {
            event.setCancelled(true);
        }
    }
}
