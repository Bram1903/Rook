/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.record.request;

import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.plugin.recording.request.RecordingRequests;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;

public final class StartCommand implements RookCommand {

    public static final CommandInfo INFO = CommandInfo.of("record start", "Record the next session of a player")
            .argument(Arguments.player("player"))
            .argument(Arguments.choice("label", RecordingLabel.class).optional())
            .argument(Arguments.choice("option", RecordOption.class).optional());

    private final RecordingRequests requests;

    public StartCommand(RecordingRequests requests) {
        this.requests = requests;
    }

    @Override
    public void run(CommandCall call) {
        RecordingLabel label = call.choice("label", RecordingLabel.UNKNOWN);
        requests.start(call, call.playerName("player"), call.onlinePlayer("player"), label, call.has("option"));
    }
}
