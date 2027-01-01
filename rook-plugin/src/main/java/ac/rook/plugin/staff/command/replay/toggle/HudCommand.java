/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.replay.toggle;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.replay.ReplayText;
import ac.rook.plugin.replay.Replays;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;

import java.util.Optional;

public final class HudCommand implements RookCommand {

    public static final CommandInfo INFO = CommandInfo.of(
                    "replay hud", "Toggle the player's scoreboard, boss bars and tab list")
            .playerOnly();

    private final ConfigHolder config;
    private final Replays replays;

    public HudCommand(ConfigHolder config, Replays replays) {
        this.config = config;
        this.replays = replays;
    }

    @Override
    public void run(CommandCall call) {
        ReplayText text = config.current().messages().command().replay();
        Optional<Boolean> on = replays.toggleHud(call.player());
        if (on.isEmpty()) {
            call.fail(text.notWatching());
        } else {
            call.reply(on.get() ? text.hudEnabled() : text.hudDisabled());
        }
    }
}
