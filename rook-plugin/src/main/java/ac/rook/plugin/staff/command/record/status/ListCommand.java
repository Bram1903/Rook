/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.record.status;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.record.RecordListText;
import ac.rook.core.recording.session.Recordings;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.saved.SavedRecordings;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.Executor;

public final class ListCommand implements RookCommand {

    public static final CommandInfo INFO = CommandInfo.of("record list", "List active, waiting and saved recordings")
            .argument(Arguments.player("player").optional());

    private static final int MAX_SHOWN = 20;

    private final ConfigHolder config;
    private final SavedRecordings saved;
    private final Executor reads;
    private final RecordingSummary summary;

    public ListCommand(Recordings recordings, ConfigHolder config, SavedRecordings saved, Executor reads) {
        this.config = config;
        this.saved = saved;
        this.reads = reads;
        this.summary = new RecordingSummary(recordings, config);
    }

    @Override
    public void run(CommandCall call) {
        if (!call.has("player")) {
            summary.reply(call);
            reads.execute(() -> list(call, saved::newest));
            return;
        }
        String player = call.playerName("player");
        reads.execute(() -> list(call, () -> saved.of(player)));
    }

    private void list(CommandCall call, Read read) {
        RecordListText text = config.current().messages().command().record().list();
        try {
            List<RecordingDetails> recordings = read.recordings();
            if (recordings.isEmpty()) {
                call.reply(text.none());
                return;
            }
            call.reply(text.count(), "count", SavedRecordings.count(recordings.size()));
            for (RecordingDetails recording : recordings.subList(0, Math.min(MAX_SHOWN, recordings.size()))) {
                call.reply(text.entry(), "file", recording.name().file());
            }
        } catch (IOException failure) {
            call.reply(text.failed(), "cause", failure.toString());
        }
    }

    @FunctionalInterface
    private interface Read {

        List<RecordingDetails> recordings() throws IOException;
    }
}
