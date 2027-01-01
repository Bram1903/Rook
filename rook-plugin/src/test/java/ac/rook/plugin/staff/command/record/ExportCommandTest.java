/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.record;

import ac.rook.core.recording.chat.ChatLine;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.plugin.recording.TestRecording;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.staff.command.StandardCommands;
import ac.rook.plugin.staff.command.TestSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ExportCommandTest {

    private static final String NAME = "20261220-100000-Steve-legit";

    private final TestSender moderator = TestSender.console("rook.command.record", "rook.gui.recordings.download");

    @TempDir
    private Path folder;

    private StandardCommands commands;

    @BeforeEach
    void start() {
        commands = new StandardCommands(folder);
    }

    @AfterEach
    void close() {
        commands.close();
    }

    @Test
    void theFileHasNoChatUnlessTheFlagIsSet() throws Exception {
        byte[] saved = save(NAME);

        commands.tester().run(moderator, "rook record export " + NAME);
        commands.awaitMessages(moderator, 1);
        assertThat(messagesOf(export(NAME))).containsExactly("<REDACTED>");

        commands.tester().run(moderator, "rook record export " + NAME + " -chat");
        commands.awaitMessages(moderator, 2);
        assertThat(messagesOf(export(NAME + "-chat"))).containsExactly("you noob");
        assertThat(export(NAME + "-chat")).hasBinaryContent(saved);
        assertThat(messagesOf(export(NAME))).containsExactly("<REDACTED>");
    }

    @Test
    void anUploadGivesTheLinkAndLeavesTheFile() throws Exception {
        save(NAME);

        commands.tester().run(moderator, "rook record export " + NAME + " upload");
        commands.awaitMessages(moderator, 2);

        assertThat(moderator.messages().getLast())
                .isEqualTo(
                        "♜ Rook » Link to " + NAME + ".rook, expires in 7 days: https://files.test/" + NAME + ".rook");
        assertThat(export(NAME)).exists();
    }

    @Test
    void namesTheFileInTheReply() throws Exception {
        save(NAME);

        commands.tester().run(moderator, "rook record export " + NAME);
        commands.awaitMessages(moderator, 1);

        assertThat(moderator.messages()).singleElement().asString().endsWith("exports/" + NAME + ".rook");
    }

    @Test
    void exportsTheNewestOfAPlayerAndReplacesAnEarlierExport() throws Exception {
        save("20261219-100000-Steve-legit");
        save(NAME);
        Files.createDirectories(export(NAME).getParent());
        Files.writeString(export(NAME), "old");

        commands.tester().run(moderator, "rook record export Steve file");
        commands.awaitMessages(moderator, 1);

        assertThat(messagesOf(export(NAME))).containsExactly("<REDACTED>");
        assertThat(export(NAME).getParent()).isDirectoryContaining("glob:**.rook");
        assertThat(export("20261219-100000-Steve-legit")).doesNotExist();
    }

    @Test
    void namesARecordingThatIsNotThere() throws Exception {
        commands.tester().run(moderator, "rook record export Nobody");
        commands.awaitMessages(moderator, 1);

        assertThat(moderator.messages()).containsExactly("♜ Rook » Recording not found: Nobody");
        assertThat(folder.resolve("exports")).doesNotExist();
    }

    @Test
    void needsThePermissionToDownload() {
        TestSender recorder = TestSender.console("rook.command.record");

        assertThat(commands.tester().fails(recorder, "rook record export " + NAME))
                .isTrue();
    }

    private static List<String> messagesOf(Path file) throws IOException {
        List<String> messages = new ArrayList<>();
        new RecordingReader(TestRecording.CODECS).read(file, record -> {
            if (record instanceof FileRecord.Event event && event.is(ChatLine.TYPE)) {
                messages.add(event.fields().text(ChatLine.MESSAGE));
            }
        });
        return messages;
    }

    private Path export(String name) {
        return folder.resolve("exports").resolve(name + ".rook");
    }

    private byte[] save(String name) throws IOException {
        UUID uniqueId = new UUID(0, 1);
        Path file = TestRecording.of(uniqueId, "Steve").closedWithChat(folder.resolve(name), "you noob");
        byte[] bytes = Files.readAllBytes(file);
        RecordingId recording = new RecordingId(RecordingName.of(name).orElseThrow(), RecordingKind.MANUAL, uniqueId);
        RecordingReader reader = new RecordingReader(TestRecording.CODECS);
        commands.storage()
                .save(RecordingDetails.of(recording, Files.size(file), reader.ends(file)), file, (_, _) -> {});
        return bytes;
    }
}
