/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.record;

import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.plugin.recording.TestRecording;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.staff.command.CommandTester;
import ac.rook.plugin.staff.command.StandardCommands;
import ac.rook.plugin.staff.command.TestSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class StatusAndListCommandsTest {

    private final TestSender moderator = TestSender.console("rook.command.record");

    @TempDir
    Path folder;

    private StandardCommands commands;
    private CommandTester tester;

    @BeforeEach
    void start() {
        commands = new StandardCommands(folder);
        tester = commands.tester();
    }

    @AfterEach
    void close() {
        commands.close();
    }

    @Test
    void statusWithNothingRecordedShowsNone() {
        tester.run(moderator, "rook record status");

        assertThat(moderator.messages()).containsExactly("♜ Rook » No recordings are running or waiting");
    }

    @Test
    void statusListsEachWaitingRecordingWithTheTimeLeft() {
        tester.server().join("Steve");
        tester.advanceTo(0);
        tester.run(moderator, "rook record start Ghost legit");
        tester.run(moderator, "rook record shadow Steve");
        moderator.messages().clear();
        tester.advanceTo(TimeUnit.SECONDS.toNanos(30));

        tester.run(moderator, "rook record status");

        assertThat(moderator.messages())
                .containsExactly(
                        "♜ Rook » Ghost will be recorded as legit if they join within 90 s",
                        "♜ Rook » Steve will be recorded as unknown after they rejoin");
    }

    @Test
    void statusOfOnePlayerWaitingOrNot() {
        tester.advanceTo(0);
        tester.run(moderator, "rook record start Ghost");
        moderator.messages().clear();

        tester.run(moderator, "rook record status Ghost");
        tester.run(moderator, "rook record status Nobody");

        assertThat(moderator.messages())
                .containsExactly(
                        "♜ Rook » Ghost will be recorded as unknown if they join within 120 s",
                        "♜ Rook » Nobody is not being recorded");
    }

    @Test
    void listWithNoFilesShowsNoneAreSaved() throws Exception {
        tester.run(moderator, "rook record list");
        commands.awaitMessages(moderator, 2);

        assertThat(moderator.messages())
                .containsExactly("♜ Rook » No recordings are running or waiting", "♜ Rook » No recordings saved yet");
    }

    @Test
    void listCountsTheSavedFilesNewestFirst() throws Exception {
        save("20261219-100000-Steve-legit", "Steve");
        save("20261220-100000-Alex-legit", "Alex");

        tester.run(moderator, "rook record list");
        commands.awaitMessages(moderator, 4);

        assertThat(moderator.messages())
                .containsExactly(
                        "♜ Rook » No recordings are running or waiting",
                        "♜ Rook » 2 saved recording(s). The newest are:",
                        "  20261220-100000-Alex-legit.rook",
                        "  20261219-100000-Steve-legit.rook");
    }

    @Test
    void listOfAPlayerHasOnlyTheirs() throws Exception {
        save("20261219-100000-Steve-legit", "Steve");
        save("20261220-100000-Alex-legit", "Alex");

        tester.run(moderator, "rook record list steve");
        commands.awaitMessages(moderator, 2);

        assertThat(moderator.messages())
                .containsExactly(
                        "♜ Rook » 1 saved recording(s). The newest are:", "  20261219-100000-Steve-legit.rook");
    }

    private void save(String name, String player) throws IOException {
        UUID uniqueId = new UUID(0, player.hashCode());
        Path file = TestRecording.of(uniqueId, player).closed(folder.resolve(name));
        RecordingId recording = new RecordingId(RecordingName.of(name).orElseThrow(), RecordingKind.MANUAL, uniqueId);
        RecordingReader reader = new RecordingReader(TestRecording.CODECS);
        commands.storage()
                .save(RecordingDetails.of(recording, Files.size(file), reader.ends(file)), file, (_, _) -> {});
    }
}
