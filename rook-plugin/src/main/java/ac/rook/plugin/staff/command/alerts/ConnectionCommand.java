/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.alerts;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.alerts.ConnectionText;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;

import java.util.UUID;

public final class ConnectionCommand implements RookCommand {

    public static final CommandInfo INFO =
            CommandInfo.of("connection", "Toggle your connection alerts").playerOnly();

    private final ConfigHolder config;
    private final AlertViewers viewers;

    public ConnectionCommand(ConfigHolder config, AlertViewers viewers) {
        this.config = config;
        this.viewers = viewers;
    }

    @Override
    public void run(CommandCall call) {
        UUID viewer = call.player().getUniqueId();
        AlertChange.require(viewers.connections().toggle(viewer), call, config);
        boolean on = viewers.connections().on(viewer);
        ConnectionText text = config.current().messages().command().connection();
        call.reply(on ? text.enabled() : text.disabled());
    }
}
