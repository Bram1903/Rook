/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.violation;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.staff.alert.combine.AsyncDelay;
import ac.rook.plugin.text.Placeholders;
import ac.rook.protocol.paper.PaperProtocol;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class MarlowNotice {

    private static final int AFTER_JOIN_MILLIS = 2_000; // so it comes below what other plugins send at the join

    private final Plugin plugin;
    private final ConfigHolder config;
    private final AsyncDelay delay;

    public MarlowNotice(Plugin plugin, ConfigHolder config) {
        this.plugin = plugin;
        this.config = config;
        this.delay = new AsyncDelay(plugin);
    }

    public void send(RookPlayer player) {
        if (plugin.isEnabled()) {
            delay.accept(() -> sendNow(player), AFTER_JOIN_MILLIS);
        }
    }

    private void sendNow(RookPlayer player) {
        Player bukkit = PaperProtocol.player(player.user());
        if (bukkit != null) {
            bukkit.sendMessage(
                    Placeholders.message(config.current().messages().notice().outdatedMarlow()));
        }
    }
}
