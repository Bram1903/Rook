/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.entry;

import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.user.ProtocolUser;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

// one player, of the server and of Rook
public record Watcher(Player player, RookPlayer checked) {

    // runs the task on their thread, or retired on any thread where they left or the plugin stopped
    public void run(Plugin plugin, Runnable task, Runnable retired) {
        if (!plugin.isEnabled() || player.getScheduler().run(plugin, _ -> task.run(), retired) == null) {
            retired.run();
        }
    }

    public ProtocolUser user() {
        return checked.user();
    }
}
