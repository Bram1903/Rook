/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.alerts;

import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;
import org.bukkit.entity.Player;

import java.util.UUID;

final class FocusCommand implements RookCommand {

    static final CommandInfo INFO = CommandInfo.of("alerts focus", "Only show the alerts of one player")
            .argument(Arguments.player("player"))
            .playerOnly();

    private final ConfigHolder config;
    private final AlertViewers viewers;

    FocusCommand(ConfigHolder config, AlertViewers viewers) {
        this.config = config;
        this.viewers = viewers;
    }

    @Override
    public void run(CommandCall call) {
        Player player = call.player("player");
        UUID viewer = call.player().getUniqueId();
        AlertChange.require(viewers.checks().set(viewer, true), call, config);
        AlertChange.require(viewers.focus(viewer, player.getUniqueId()), call, config);
        call.reply(config.current().messages().command().alerts().focus(), "player", player.getName());
    }
}
