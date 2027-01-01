/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.debug;

import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.diagnostics.lag.DebugLag;
import ac.rook.plugin.diagnostics.monitor.Monitor;
import ac.rook.plugin.staff.command.RegisteredCommand;

import java.util.List;

public final class DebugCommands {

    private DebugCommands() {}

    public static List<RegisteredCommand> of(ConfigHolder config, DebugLag lag, Monitor monitor) {
        return List.of(
                new RegisteredCommand(LagCommand.INFO, new LagCommand(config, lag)),
                new RegisteredCommand(MonitorCommand.INFO, new MonitorCommand(config, monitor)));
    }
}
