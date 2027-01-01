/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.replay;

import ac.rook.plugin.replay.Replays;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;

import java.time.Duration;

final class SeekCommand implements RookCommand {

    private static final String SECONDS = "seconds";

    static final CommandInfo INFO = CommandInfo.of("replay seek", "Go to a time in the replay")
            .argument(Arguments.number(SECONDS, 0, ReplayCommand.MAX_SECONDS, 10, 30, 60))
            .playerOnly();

    private final Replays replays;

    SeekCommand(Replays replays) {
        this.replays = replays;
    }

    @Override
    public void run(CommandCall call) {
        replays.seek(call.player(), Duration.ofSeconds(call.number(SECONDS))).ifPresent(call::fail);
    }
}
