/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.replay.guest;

import ac.rook.plugin.replay.Replays;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;
import org.bukkit.entity.Player;

// needs an invite and no permission
public final class JoinCommand implements RookCommand {

    private static final String HOST = "host";

    private final Replays replays;

    private JoinCommand(Replays replays) {
        this.replays = replays;
    }

    public static RegisteredCommand registered(Replays replays) {
        CommandInfo info = CommandInfo.of("replay join", "Join a replay you are invited to")
                .argument(Arguments.text(HOST))
                .playerOnly()
                .allowing(sender ->
                        sender instanceof Player player && replays.guests().invited(player));
        return new RegisteredCommand(info, new JoinCommand(replays));
    }

    @Override
    public void run(CommandCall call) {
        replays.guests().join(call.player(), call.text(HOST));
    }
}
