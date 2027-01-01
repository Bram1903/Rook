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
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;
import ac.rook.plugin.staff.command.argument.type.RecordingArgument;

import java.time.Duration;

public final class ReplayCommand implements RookCommand {

    public static final String PERMISSION = "rook.command.replay";

    private static final String RECORDING = "recording";
    private static final String SECONDS = "seconds";
    static final int MAX_SECONDS = (int) Duration.ofDays(1).toSeconds();

    private final Replays replays;

    private ReplayCommand(Replays replays) {
        this.replays = replays;
    }

    public static RegisteredCommand registered(Replays replays) {
        CommandInfo info = CommandInfo.of("replay", "Play a recording or the newest one of a player")
                .argument(new RecordingArgument(RECORDING, () -> replays.names().suggestions()))
                .argument(Arguments.number(SECONDS, 0, MAX_SECONDS, 10, 30, 60).optional())
                .playerOnly();
        return new RegisteredCommand(info, new ReplayCommand(replays));
    }

    @Override
    public void run(CommandCall call) {
        int from = call.has(SECONDS) ? call.number(SECONDS) : 0;
        replays.watch(call.player(), call.text(RECORDING), Duration.ofSeconds(from));
    }
}
