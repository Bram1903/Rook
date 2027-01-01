/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.export;

import ac.rook.core.RookLogger;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.command.CommandText;
import ac.rook.core.config.message.command.record.RecordExportText;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.saved.SavedRecordings;
import ac.rook.plugin.text.FileSize;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.text.server.ServerPath;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

// exports recordings one after another, and sends staff where each one is
public final class StaffExports {

    public static final String PERMISSION = "rook.gui.recordings.download";

    private final ConfigHolder config;
    private final SavedRecordings recordings;
    private final RecordingExports exports;
    private final UploadService uploads;
    private final Executor thread = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("Rook Recording Export").factory());

    public StaffExports(
            ConfigHolder config, SavedRecordings recordings, RecordingExports exports, UploadService uploads) {
        this.config = config;
        this.recordings = recordings;
        this.exports = exports;
        this.uploads = uploads;
    }

    // of the recording of that name, or the newest one of the player
    public void export(CommandSender staff, String name, ExportOptions options) {
        thread.execute(() -> {
            try {
                Optional<RecordingDetails> recording = recordings.named(name);
                Optional<Path> file =
                        recording.isPresent() ? write(staff, recording.get(), options.chat()) : Optional.empty();
                if (file.isEmpty()) {
                    send(staff, text().replay().noRecording(), "file", name);
                } else if (options.upload()) {
                    upload(staff, file.get());
                } else {
                    String path = ServerPath.text(file.get());
                    sendCopied(staff, exportText().file(), path, path);
                }
            } catch (IOException | RuntimeException failure) {
                RookLogger.LOG.warn("Failed to export recording {}", name, failure);
                send(staff, exportText().failed(), "cause", cause(failure));
            }
        });
    }

    private Optional<Path> write(CommandSender staff, RecordingDetails recording, boolean chat) throws IOException {
        if (recordings.needsDownload(recording)) {
            send(
                    staff,
                    text().replay().downloading(),
                    "player",
                    recording.player(),
                    "size",
                    FileSize.text(recording.bytes()));
        }
        return exports.write(recording, chat);
    }

    // the file stays, so staff can still send it where the upload fails
    private void upload(CommandSender staff, Path file) {
        String path = ServerPath.text(file);
        send(staff, exportText().uploading(), "file", path);
        try {
            URI link = uploads.upload(file);
            RookLogger.LOG.info("{} uploaded {} to {}", staff.getName(), path, link.getHost());
            Message message =
                    staff instanceof Player ? exportText().link() : exportText().consoleLink();
            sendCopied(staff, message, file.getFileName().toString(), link.toString());
        } catch (IOException | RuntimeException failure) {
            RookLogger.LOG.warn("Failed to upload {}", path, failure);
            send(staff, exportText().notUploaded(), "file", path, "cause", cause(failure));
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    private static void sendCopied(CommandSender staff, Message message, String file, String copied) {
        staff.sendMessage(Placeholders.message(
                        message, "file", file, "link", copied, "days", Integer.toString(UploadService.DAYS))
                .clickEvent(ClickEvent.copyToClipboard(copied)));
    }

    private static void send(CommandSender staff, Message message, String... placeholders) {
        staff.sendMessage(Placeholders.message(message, placeholders));
    }

    private static String cause(Exception failure) {
        return failure instanceof IOException && failure.getMessage() != null
                ? failure.getMessage()
                : failure.toString();
    }

    private RecordExportText exportText() {
        return text().record().export();
    }

    private CommandText text() {
        return config.current().messages().command();
    }
}
