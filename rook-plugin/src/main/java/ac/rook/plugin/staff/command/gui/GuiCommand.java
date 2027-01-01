/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.gui;

import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.gui.home.RookGuis;
import ac.rook.plugin.staff.gui.open.GuiRunner;
import org.bukkit.entity.Player;

public final class GuiCommand implements RookCommand {

    public static final CommandInfo INFO =
            CommandInfo.of("gui", "Open the staff GUI").playerOnly();

    private final GuiRunner runner;
    private final RookGuis guis;

    public GuiCommand(GuiRunner runner, RookGuis guis) {
        this.runner = runner;
        this.guis = guis;
    }

    @Override
    public void run(CommandCall call) {
        Player viewer = call.player();
        runner.open(viewer, guis.home(viewer));
    }
}
