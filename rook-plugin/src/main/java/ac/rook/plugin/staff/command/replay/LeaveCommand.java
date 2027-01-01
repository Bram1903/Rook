/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.replay;

import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.replay.Replays;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.RookCommand;
import org.bukkit.entity.Player;

final class LeaveCommand implements RookCommand {

    private final ConfigHolder config;
    private final Replays replays;

    private LeaveCommand(ConfigHolder config, Replays replays) {
        this.config = config;
        this.replays = replays;
    }

    // a guest may have no permission
    static RegisteredCommand registered(ConfigHolder config, Replays replays) {
        CommandInfo info = CommandInfo.of("replay leave", "Leave the replay")
                .playerOnly()
                .allowing(sender -> sender.hasPermission(ReplayCommand.PERMISSION)
                        || sender instanceof Player player && replays.watches(player));
        return new RegisteredCommand(info, new LeaveCommand(config, replays));
    }

    @Override
    public void run(CommandCall call) {
        if (!replays.leave(call.player())) {
            call.fail(config.current().messages().command().replay().notWatching());
        }
    }
}
