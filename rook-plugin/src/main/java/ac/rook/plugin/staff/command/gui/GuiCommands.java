/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.gui;

import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.gui.home.RookGuis;
import ac.rook.plugin.staff.gui.open.GuiRunner;

import java.util.List;

public final class GuiCommands {

    private GuiCommands() {}

    public static List<RegisteredCommand> of(GuiRunner guis, RookGuis rookGuis) {
        return List.of(
                new RegisteredCommand(GuiCommand.INFO, new GuiCommand(guis, rookGuis)),
                new RegisteredCommand(ProfileCommand.INFO, new ProfileCommand(guis, rookGuis)));
    }
}
