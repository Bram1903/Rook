/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.record.status;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.command.record.RecordStatusText;
import ac.rook.core.config.message.command.record.RecordText;
import ac.rook.core.recording.limit.SessionLimit;
import ac.rook.core.recording.request.WaitingRecordings;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.core.recording.session.RecordingSession;
import ac.rook.core.recording.session.Recordings;
import ac.rook.plugin.recording.storage.RecordingStorage;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;
import ac.rook.plugin.storage.upload.UploadStatus;
import ac.rook.plugin.text.FileSize;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.text.TimeText;
import ac.rook.protocol.paper.PaperProtocol;
import ac.rook.protocol.user.ProtocolUser;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class StatusCommand implements RookCommand {

    public static final CommandInfo INFO = CommandInfo.of(
                    "record status", "Show the recording status of one or all players")
            .argument(Arguments.player("player").optional());

    private static final double HOUR = TimeUnit.HOURS.toNanos(1);

    private final Recordings recordings;
    private final RecordingStorage storage;
    private final ConfigHolder config;
    private final RecordingSummary summary;

    public StatusCommand(Recordings recordings, RecordingStorage storage, ConfigHolder config) {
        this.recordings = recordings;
        this.storage = storage;
        this.config = config;
        this.summary = new RecordingSummary(recordings, config);
    }

    @Override
    public void run(CommandCall call) {
        if (!call.has("player")) {
            summary.reply(call);
            storage.uploads().ifPresent(uploads -> replyUploads(call, uploads));
            return;
        }
        String name = call.playerName("player");
        RecordText text = config.current().messages().command().record();
        long now = call.nanos();
        Player player = call.onlinePlayer("player").orElse(null);
        ProtocolUser user = player != null ? PaperProtocol.user(player) : null;
        if (user == null) {
            replyWaiting(call, text, name, now);
            return;
        }
        recordings.execute(user, session -> call.reply(template(session, text), placeholders(session, text, now)));
    }

    private void replyUploads(CommandCall call, UploadStatus uploads) {
        RecordStatusText text = config.current().messages().command().record().status();
        if (uploads.waiting() > 0) {
            call.reply(text.uploading(), "count", Integer.toString(uploads.waiting()));
        }
        uploads.failing()
                .ifPresent(failing ->
                        call.reply(text.notStored(), "time", TimeText.of(failing.since()), "cause", failing.cause()));
    }

    private void replyWaiting(CommandCall call, RecordText text, String name, long now) {
        WaitingRecordings.Waiting waiting = recordings.waiting().waitingFor(name, now);
        if (waiting == null) {
            call.reply(text.notRecording(), "player", name);
            return;
        }
        RecordingSummary.waiting(call, text, waiting, now);
    }

    private Message template(RecordingSession session, RecordText text) {
        if (!recordings.open().contains(session)) {
            return session.endedBy() != null ? text.status().ended() : text.notRecording();
        }
        return session.reasons().manual()
                ? text.status().recorded()
                : text.status().everyPlayer();
    }

    private String[] placeholders(RecordingSession session, RecordText text, long now) {
        long openBytes = openBytes();
        String saved = savedLine(session, text.status());
        return new String[] {
            "player", session.user().name(),
            "label", session.reasons().label().word(),
            "size", FileSize.text(session.written()),
            "bound", Long.toString(SessionLimit.MAX_BYTES / FileSize.MEBIBYTE),
            "hours", decimal((now - session.openedNanos()) / HOUR),
            "hour_bound", Long.toString(TimeUnit.NANOSECONDS.toHours(SessionLimit.MAX_NANOS)),
            "all_open", FileSize.text(openBytes),
            "all_open_bound", Integer.toString(config.current().recordings().maxOpenMebibytes()),
            "saved", saved,
            "reason", session.endedBy() != null ? session.endedBy() : ""
        };
    }

    private long openBytes() {
        long written = 0;
        for (RecordingSession open : recordings.open()) {
            written += open.reasons().manual() ? 0 : open.written();
        }
        return written;
    }

    private String savedLine(RecordingSession session, RecordStatusText text) {
        List<SaveReason> saveReasons = config.current().recordings().saveReasons();
        SaveReason reason = session.reasons().saveReason(saveReasons);
        if (reason != null) {
            return words(text.savedAs(), "reason", reason.word());
        }
        List<String> words = new ArrayList<>();
        saveReasons.forEach(each -> words.add(each.word()));
        String reasons = words.isEmpty() ? "nothing" : String.join(" or ", words);
        return words(text.deletedUnless(), "reasons", reasons);
    }

    private static String words(Message message, String... placeholders) {
        return Placeholders.plain(Placeholders.message(message, placeholders));
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
