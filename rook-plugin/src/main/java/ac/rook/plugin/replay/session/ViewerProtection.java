/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.session;

import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

final class ViewerProtection {

    private static final int STAY_TICKS = 40; // a server kicks a player who floats for 80, and an idle one much later

    private final Plugin plugin;
    private final Set<UUID> viewers = ConcurrentHashMap.newKeySet();

    public ViewerProtection(Plugin plugin) {
        this.plugin = plugin;
    }

    public boolean covers(Entity entity) {
        return entity instanceof Player && viewers.contains(entity.getUniqueId());
    }

    public void start(Player viewer) {
        viewers.add(viewer.getUniqueId());
        viewer.closeInventory();
        viewer.clearActiveItem();
        everyOther(viewer, other -> other.hidePlayer(plugin, viewer));
        keepOnline(viewer);
    }

    public void end(Player viewer) {
        if (viewers.remove(viewer.getUniqueId())) {
            everyOther(viewer, other -> other.showPlayer(plugin, viewer));
        }
    }

    void hideAllFrom(Player joined) {
        for (UUID uuid : viewers) {
            Player viewer = Bukkit.getPlayer(uuid);
            if (viewer != null) {
                joined.hidePlayer(plugin, viewer);
            }
        }
    }

    private void keepOnline(Player viewer) {
        viewer.getScheduler()
                .runAtFixedRate(
                        plugin,
                        task -> {
                            if (covers(viewer)) {
                                viewer.resetIdleDuration();
                                ((CraftPlayer) viewer).getHandle().connection.resetFlyingTicks();
                            } else {
                                task.cancel();
                            }
                        },
                        null,
                        STAY_TICKS,
                        STAY_TICKS);
    }

    private void everyOther(Player viewer, Consumer<Player> task) {
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(viewer)) {
                continue;
            }
            if (Bukkit.isOwnedByCurrentRegion(other)) {
                task.accept(other);
            } else {
                other.getScheduler().run(plugin, _ -> task.accept(other), null);
            }
        }
    }
}
