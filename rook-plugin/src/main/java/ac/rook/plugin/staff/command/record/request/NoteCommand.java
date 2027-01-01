/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.record.request;

import ac.rook.plugin.recording.request.RecordingRequests;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;

public final class NoteCommand implements RookCommand {

    public static final CommandInfo INFO = CommandInfo.of("record note", "Add a note to a player's recording")
            .argument(Arguments.player("player"))
            .argument(Arguments.greedyText("text"));

    private final RecordingRequests requests;

    public NoteCommand(RecordingRequests requests) {
        this.requests = requests;
    }

    @Override
    public void run(CommandCall call) {
        requests.note(call, call.player("player"), call.text("text"));
    }
}
