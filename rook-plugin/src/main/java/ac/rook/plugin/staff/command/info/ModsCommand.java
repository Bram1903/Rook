/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.info;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.ModsText;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.player.OnlinePlayers;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;

import java.util.List;
import java.util.stream.Collectors;

final class ModsCommand implements RookCommand {

    static final CommandInfo INFO =
            CommandInfo.of("mods", "Show the detected mods of a player").argument(Arguments.player("player"));

    private final ConfigHolder config;
    private final OnlinePlayers online;

    ModsCommand(ConfigHolder config, OnlinePlayers online) {
        this.config = config;
        this.online = online;
    }

    @Override
    public void run(CommandCall call) {
        RookPlayer player = online.of(call.player("player"));
        List<ListedMod> found = player == null ? List.of() : player.mods().found();
        ModsText text = config.current().messages().command().mods();
        String name = call.playerName("player");
        if (found.isEmpty()) {
            call.reply(text.none(), "player", name);
            return;
        }
        String mods = found.stream().map(ListedMod::name).collect(Collectors.joining(", "));
        call.reply(text.found(), "player", name, "mods", mods);
    }
}
