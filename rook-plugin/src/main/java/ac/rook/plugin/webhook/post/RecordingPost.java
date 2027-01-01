/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.post;

import ac.rook.api.recording.RookRecordingLabel;
import ac.rook.api.recording.event.RookRecordingSaveEvent;
import ac.rook.api.recording.store.RookStoredRecording;
import ac.rook.core.config.DurationText;
import ac.rook.plugin.text.FileSize;
import ac.rook.plugin.webhook.config.RecordingPostConfig;
import ac.rook.plugin.webhook.discord.DiscordMessage;
import ac.rook.plugin.webhook.discord.DiscordText;

import java.nio.file.Path;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

final class RecordingPost extends WebhookPost<RookRecordingSaveEvent> {

    private final RecordingPostConfig config;
    private final PostSender sender;
    private final Consumer<Path> delete;

    RecordingPost(RecordingPostConfig config, PostSender sender, Consumer<Path> delete) {
        super(RookRecordingSaveEvent.class);
        this.config = config;
        this.sender = sender;
        this.delete = delete;
    }

    @Override
    protected void on(RookRecordingSaveEvent event) {
        Path file = event.file();
        RookStoredRecording recording = event.recording();
        DiscordText text = sender.text(event.user())
                .put("reason", reason(event))
                .put("length", recording.length().map(RecordingPost::length).orElse("unknown"))
                .putMarkdown("start", "<t:" + recording.start().getEpochSecond() + ":f>")
                .put("checks", checks(recording.flags()))
                .put("punishments", recording.punishments() == 0 ? "" : Integer.toString(recording.punishments()))
                .put("file", file.getFileName().toString())
                .put("size", FileSize.text(file.toFile().length()) + " MiB");
        DiscordMessage message = sender.message(event.user(), text).file(file, text.markdown(config.withoutFile()));
        sender.send(message, result -> {
            if (result.withFile() && config.deleteAfterSending()) {
                delete.accept(file);
            }
        });
    }

    // the label where it has one, and what a plugin wrote where it saved the recording
    private static String reason(RookRecordingSaveEvent event) {
        String name = event.label()
                .map(RookRecordingLabel::name)
                .orElseGet(() -> event.reason().name())
                .toLowerCase(Locale.ROOT);
        return event.recording().savedFor().map(why -> name + ", " + why).orElse(name);
    }

    private static String length(Duration length) {
        return DurationText.text(length.truncatedTo(ChronoUnit.SECONDS));
    }

    // the check that flagged most at the front
    private static String checks(Map<String, Integer> flags) {
        return flags.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(check -> check.getKey() + " ×" + check.getValue())
                .collect(Collectors.joining(", "));
    }
}
