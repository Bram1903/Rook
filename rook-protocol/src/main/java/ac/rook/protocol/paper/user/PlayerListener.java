/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper.user;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.function.Predicate;
import java.util.logging.Logger;

public final class PlayerListener implements Listener {
    // seen on Paper 1.16.5 with fifty joining at once: a channel's thread writes the login seconds behind the join
    private static final long CHECK_DELAY_TICKS = 40;

    private final PlayerBinding binding;
    private final PlayerKick kick;
    private final Predicate<Player> hasClient;
    private final Logger logger;

    public PlayerListener(PlayerBinding binding, PlayerKick kick, Predicate<Player> hasClient, Logger logger) {
        this.binding = binding;
        this.kick = kick;
        this.hasClient = hasClient;
        this.logger = logger;
    }

    // first of every listener, so the player is there for every join listener
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // a plugin can make a player with the unique id of one online, whose user stays with that one
        if (binding.bound(player) && !hasClient.test(player)) {
            return;
        }
        if (!binding.playerReady(player)) {
            kick.later(player, () -> checkUser(player), CHECK_DELAY_TICKS);
        }
    }

    private void checkUser(Player player) {
        if (binding.withoutUser(player)) {
            kickUnread(player);
        } else if (binding.waiting(player)) {
            kick.later(player, () -> checkUser(player), CHECK_DELAY_TICKS);
        }
    }

    private void kickUnread(Player player) {
        if (hasClient.test(player)) {
            logger.warning("Kicked " + player.getName() + ", whose connection Rook did not inject");
            kick.kick(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (binding.quitWithoutUser(player) && hasClient.test(player)) {
            logger.warning("Failed to find the user of " + player.getName());
        }
    }
}
