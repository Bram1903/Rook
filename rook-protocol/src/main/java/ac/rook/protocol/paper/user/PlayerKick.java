/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper.user;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class PlayerKick {

    private static final Component REASON = Component.text("Please reconnect, Rook started after you connected");
    private static final long NEXT_TICK = 1;

    private final Plugin plugin;

    public PlayerKick(Plugin plugin) {
        this.plugin = plugin;
    }

    public void kick(Player player) {
        later(player, () -> player.kick(REASON), NEXT_TICK);
    }

    public void later(Player player, Runnable task, long ticks) {
        player.getScheduler().execute(plugin, task, null, ticks);
    }
}
