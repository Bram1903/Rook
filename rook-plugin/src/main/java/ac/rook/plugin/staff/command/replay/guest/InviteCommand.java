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
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;

public final class InviteCommand implements RookCommand {

    private static final String PLAYER = "player";

    public static final CommandInfo INFO = CommandInfo.of("replay invite", "Invite a player to watch with you")
            .argument(Arguments.player(PLAYER))
            .playerOnly();

    private final Replays replays;

    public InviteCommand(Replays replays) {
        this.replays = replays;
    }

    @Override
    public void run(CommandCall call) {
        call.reply(replays.invitations().invite(call.player(), call.player(PLAYER)));
    }
}
