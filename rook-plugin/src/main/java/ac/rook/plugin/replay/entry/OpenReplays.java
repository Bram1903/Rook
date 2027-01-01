/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.entry;

import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

// the players in a replay, or about to enter one
final class OpenReplays {

    private final Set<UUID> hosts = new HashSet<>();
    private final Set<UUID> guests = new HashSet<>();

    synchronized boolean has(Player player) {
        return hosts.contains(player.getUniqueId()) || guests.contains(player.getUniqueId());
    }

    synchronized boolean start(Player player, int max) {
        return hosts.size() < max && hosts.add(player.getUniqueId());
    }

    synchronized void join(Player player) {
        guests.add(player.getUniqueId());
    }

    synchronized void end(Player player) {
        hosts.remove(player.getUniqueId());
        guests.remove(player.getUniqueId());
    }
}
