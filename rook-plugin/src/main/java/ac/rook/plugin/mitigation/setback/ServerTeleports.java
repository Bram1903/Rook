/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.setback;

import ac.rook.plugin.runtime.PacketClock;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToIntFunction;

// when the server last put a player somewhere else, a setback aside
public final class ServerTeleports implements Listener {

    private final Map<UUID, LastTeleport> lastTeleports = new ConcurrentHashMap<>();
    private final ToIntFunction<Player> numbers;

    public ServerTeleports() {
        this(TeleportNumbers.forServer());
    }

    ServerTeleports(ToIntFunction<Player> numbers) {
        this.numbers = numbers;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        moved(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onVehicleTeleport(EntityTeleportEvent event) {
        for (Entity passenger : event.getEntity().getPassengers()) {
            if (passenger instanceof Player player) {
                moved(player);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        moved(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        moved(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        lastTeleports.remove(event.getPlayer().getUniqueId());
    }

    // ahead of each start and end of a server tick, by which every teleport before it was seen
    public void follow(Player player, long nanos) {
        LastTeleport last = last(player);
        int number = numbers.applyAsInt(player);
        if (last.number != number) {
            last.number = number;
            last.nanos = nanos;
        }
    }

    private void moved(Player player) {
        last(player).nanos = PacketClock.nanos();
    }

    private LastTeleport last(Player player) {
        return lastTeleports.computeIfAbsent(player.getUniqueId(), _ -> new LastTeleport());
    }

    boolean movedAfter(Player player, long nanos) {
        follow(player, PacketClock.nanos());
        return last(player).nanos > nanos;
    }

    // a setback raises the same event and takes the same number as any other teleport
    void setBack(Player player, Runnable teleport) {
        follow(player, PacketClock.nanos());
        LastTeleport last = last(player);
        long nanos = last.nanos;
        teleport.run();
        last.number = numbers.applyAsInt(player);
        last.nanos = nanos;
    }

    // only the thread of the player reads and writes it, which on Folia is not always the same one
    private static final class LastTeleport {

        private volatile long nanos = Long.MIN_VALUE;
        private volatile int number;
    }
}
