/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.alerts;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.alerts.AlertsText;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;

import java.util.UUID;

public final class AlertsCommand implements RookCommand {

    public static final CommandInfo INFO =
            CommandInfo.of("alerts", "Toggle your alerts").playerOnly();

    private final ConfigHolder config;
    private final AlertViewers viewers;

    public AlertsCommand(ConfigHolder config, AlertViewers viewers) {
        this.config = config;
        this.viewers = viewers;
    }

    @Override
    public void run(CommandCall call) {
        AlertsText text = config.current().messages().command().alerts();
        UUID viewer = call.player().getUniqueId();
        AlertChange.require(viewers.toggleChecks(viewer), call, config);
        boolean on = viewers.checks().on(viewer);
        call.reply(on ? text.enabled() : text.disabled());
    }
}
