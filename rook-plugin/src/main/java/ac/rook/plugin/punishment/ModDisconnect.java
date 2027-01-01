/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.text.Placeholders;
import ac.rook.protocol.paper.PaperProtocol;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class ModDisconnect {

    private final Plugin plugin;
    private final ConfigHolder config;

    public ModDisconnect(Plugin plugin, ConfigHolder config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void disconnect(RookPlayer player, ListedMod mod) {
        Player bukkit = plugin.isEnabled() ? PaperProtocol.player(player.user()) : null;
        if (bukkit != null) {
            Message text = config.current().messages().disconnect().mod();
            bukkit.getScheduler().run(plugin, _ -> bukkit.kick(Placeholders.message(text, "mod", mod.name())), null);
        }
    }
}
