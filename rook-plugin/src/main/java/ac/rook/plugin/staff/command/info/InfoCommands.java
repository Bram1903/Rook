/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.info;

import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.player.OnlinePlayers;
import ac.rook.plugin.staff.command.RegisteredCommand;

import java.util.List;

public final class InfoCommands {

    private InfoCommands() {}

    public static List<RegisteredCommand> of(ConfigHolder config, OnlinePlayers online) {
        return List.of(new RegisteredCommand(ModsCommand.INFO, new ModsCommand(config, online)));
    }
}
