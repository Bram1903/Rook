/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.listener.state;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.plugin.mitigation.MitigatedPlayers;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Without the client's sprint the server takes no food for it, and every hit from a jump is a critical one
public final class SprintListener implements Listener {

    private final Plugin plugin;
    private final MitigatedPlayers players;
    private final Map<UUID, ScheduledTask> resyncs = new ConcurrentHashMap<>();

    public SprintListener(Plugin plugin, MitigatedPlayers players) {
        this.plugin = plugin;
        this.players = players;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerToggleSprint(PlayerToggleSprintEvent event) {
        Player player = event.getPlayer();
        if (event.isSprinting()) {
            players.cancelWhileActive(event, player, MitigationType.SPRINT);
        }
        ScheduledTask resync = event.isCancelled() ? resync(player) : null;
        end(resync == null ? resyncs.remove(player.getUniqueId()) : resyncs.put(player.getUniqueId(), resync));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        end(resyncs.remove(event.getPlayer().getUniqueId()));
    }

    private static void end(@Nullable ScheduledTask resync) {
        if (resync != null) {
            resync.cancel();
        }
    }

    private @Nullable ScheduledTask resync(Player player) {
        return player.getScheduler()
                .runAtFixedRate(
                        plugin,
                        task -> {
                            if (players.sprintResyncDue(player)) {
                                player.setSprinting(true);
                                resyncs.remove(player.getUniqueId(), task);
                                task.cancel();
                            }
                        },
                        null,
                        1,
                        1);
    }
}
