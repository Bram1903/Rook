/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.record;

import ac.rook.plugin.recording.export.ExportOptions;
import ac.rook.plugin.recording.export.StaffExports;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;
import ac.rook.plugin.staff.command.argument.type.RecordingArgument;

import java.util.List;
import java.util.function.Supplier;

// for somebody who is not on the server, such as to report a false flag
record ExportCommand(StaffExports exports) implements RookCommand {

    private static final String RECORDING = "recording";
    private static final String TARGET = "target";
    private static final String CHAT = "-chat";

    static RegisteredCommand registered(StaffExports exports, Supplier<List<String>> names) {
        CommandInfo info = CommandInfo.of("record export", "Export a recording to a file without chat")
                .argument(new RecordingArgument(RECORDING, names))
                .argument(Arguments.choice(TARGET, Target.class).optional())
                .flag(CHAT);
        return new RegisteredCommand(
                info.allowing(sender ->
                        sender.hasPermission(info.permission()) && sender.hasPermission(StaffExports.PERMISSION)),
                new ExportCommand(exports));
    }

    @Override
    public void run(CommandCall call) {
        boolean upload = call.choice(TARGET, Target.FILE) == Target.UPLOAD;
        exports.export(call.sender(), call.text(RECORDING), new ExportOptions(upload, call.flag(CHAT)));
    }

    private enum Target {
        FILE,
        UPLOAD
    }
}
