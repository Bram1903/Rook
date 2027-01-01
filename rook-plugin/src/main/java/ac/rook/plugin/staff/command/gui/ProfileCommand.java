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
import ac.rook.plugin.staff.command.argument.Arguments;
import ac.rook.plugin.staff.gui.home.RookGuis;
import ac.rook.plugin.staff.gui.open.GuiRunner;

public final class ProfileCommand implements RookCommand {

    public static final CommandInfo INFO = CommandInfo.of("profile", "Open the profile of a player")
            .argument(Arguments.player("player"))
            .playerOnly();

    private final GuiRunner runner;
    private final RookGuis guis;

    public ProfileCommand(GuiRunner runner, RookGuis guis) {
        this.runner = runner;
        this.guis = guis;
    }

    @Override
    public void run(CommandCall call) {
        runner.open(call.player(), guis.profile(call.playerName("player")));
    }
}
