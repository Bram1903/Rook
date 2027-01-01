/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.alerts;

import ac.rook.api.user.RookUsers;
import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.command.RegisteredCommand;

import java.util.List;

public final class AlertCommands {

    private AlertCommands() {}

    public static List<RegisteredCommand> of(ConfigHolder config, AlertViewers viewers, RookUsers users) {
        return List.of(
                new RegisteredCommand(AlertsCommand.INFO, new AlertsCommand(config, viewers)),
                new RegisteredCommand(FocusCommand.INFO, new FocusCommand(config, viewers)),
                new RegisteredCommand(VerboseCommand.INFO, new VerboseCommand(config, viewers)),
                new RegisteredCommand(MitigationsCommand.INFO, new MitigationsCommand(config, viewers)),
                new RegisteredCommand(ActiveMitigationsCommand.INFO, new ActiveMitigationsCommand(config, users)),
                new RegisteredCommand(ConnectionCommand.INFO, new ConnectionCommand(config, viewers)),
                new RegisteredCommand(TestCommand.INFO, new TestCommand(config, viewers)));
    }
}
