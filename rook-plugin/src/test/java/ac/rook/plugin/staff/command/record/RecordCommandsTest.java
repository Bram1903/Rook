/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.record;

import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.core.recording.request.WaitingRecordings;
import ac.rook.plugin.staff.command.CommandTester;
import ac.rook.plugin.staff.command.StandardCommands;
import ac.rook.plugin.staff.command.TestSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class RecordCommandsTest {

    private final TestSender moderator = TestSender.console("rook.command.record");

    @TempDir
    Path folder;

    private StandardCommands commands;
    private CommandTester tester;

    @BeforeEach
    void start() {
        commands = new StandardCommands(folder);
        tester = commands.tester();
        tester.advanceTo(1_000);
    }

    @AfterEach
    void close() {
        commands.close();
    }

    @Test
    void startWaitsForAPlayerOfflineAsUnknown() {
        assertThat(tester.run(moderator, "rook record start Ghost")).isEqualTo(1);

        assertThat(moderator.messages()).containsExactly("♜ Rook » Ghost will be recorded as unknown when they rejoin");
        assertThat(waitsFor("Ghost")).isEqualTo(new RecordingRequest(RecordingLabel.UNKNOWN, "CONSOLE", false));
    }

    @Test
    void startLetsMitigationsRunWhenRequested() {
        assertThat(tester.run(moderator, "rook record start Ghost cheating mitigate"))
                .isEqualTo(1);

        assertThat(moderator.messages())
                .containsExactly("♜ Rook » Ghost will be recorded as cheating when they rejoin, with mitigations on");
        assertThat(waitsFor("Ghost")).isEqualTo(new RecordingRequest(RecordingLabel.CHEATING, "CONSOLE", true));
    }

    @Test
    void startKicksAPlayerOnlineFoundByNameOrUuid() {
        TestSender steve = tester.server().join("Steve");
        TestSender alex = tester.server().join("Alex");

        tester.run(moderator, "rook record start steve legit");
        tester.run(moderator, "rook record start " + alex.uniqueId() + " cheating");

        assertThat(steve.kicks()).containsExactly("Rook will record your next session. Please rejoin");
        assertThat(alex.kicks()).hasSize(1);
        assertThat(moderator.messages())
                .containsExactly(
                        "♜ Rook » Steve will be recorded as legit when they rejoin",
                        "♜ Rook » Alex will be recorded as cheating when they rejoin");
        assertThat(waitsFor("Steve").label()).isEqualTo(RecordingLabel.LEGIT);
        assertThat(waitsFor("Alex").label()).isEqualTo(RecordingLabel.CHEATING);
    }

    @Test
    void startWithALabelItDoesNotKnowStartsNothing() {
        assertThat(tester.run(moderator, "rook record start Ghost sometimes")).isZero();

        assertThat(moderator.messages()).containsExactly("♜ Rook » Unknown label: sometimes");
        assertThat(commands.recordings().waiting().waiting(1_000)).isEmpty();
    }

    @Test
    void startSuggestsWhoIsOnlineThenTheLabels() {
        tester.server().join("Steve");

        assertThat(tester.suggestions(moderator, "rook record start ")).containsExactly("Steve");
        assertThat(tester.suggestions(moderator, "rook record start Steve "))
                .containsExactlyInAnyOrder("legit", "cheating", "unknown");
    }

    @Test
    void shadowWaitsForAPlayerOnlineToLeave() {
        TestSender steve = tester.server().join("Steve");

        tester.run(moderator, "rook record shadow Steve");

        assertThat(steve.kicks()).isEmpty();
        assertThat(moderator.messages())
                .containsExactly("♜ Rook » Steve will be recorded if they rejoin within a minute");
        assertThat(commands.recordings().waiting().shadows())
                .extracting(WaitingRecordings.Waiting::name)
                .containsExactly("Steve");
    }

    @Test
    void shadowNeedsThePlayerOnline() {
        assertThat(tester.run(moderator, "rook record shadow Ghost")).isZero();

        assertThat(moderator.messages()).containsExactly("♜ Rook » Ghost is not online");
        assertThat(commands.recordings().waiting().shadows()).isEmpty();
    }

    @Test
    void stopRepliesThatAPlayerWithNoRecordingIsNotRecorded() {
        tester.server().join("Steve");

        assertThat(tester.run(moderator, "rook record stop Ghost")).isZero();
        assertThat(tester.run(moderator, "rook record stop Steve")).isZero();

        assertThat(moderator.messages())
                .containsExactly("♜ Rook » Ghost is not being recorded", "♜ Rook » Steve is not being recorded");
    }

    @Test
    void cancelDropsAStartThenRepliesThatNothingWaits() {
        tester.run(moderator, "rook record start Ghost");
        moderator.messages().clear();

        assertThat(tester.run(moderator, "rook record cancel Ghost")).isEqualTo(1);
        assertThat(tester.run(moderator, "rook record cancel Ghost")).isZero();

        assertThat(moderator.messages())
                .containsExactly(
                        "♜ Rook » Cancelled the recording of Ghost", "♜ Rook » No recording is waiting for Ghost");
    }

    @Test
    void cancelDropsTheShadowOfAPlayerOnline() {
        tester.server().join("Steve");
        tester.run(moderator, "rook record shadow Steve");

        tester.run(moderator, "rook record cancel Steve");

        assertThat(commands.recordings().waiting().shadows()).isEmpty();
        assertThat(moderator.messages()).last().isEqualTo("♜ Rook » Cancelled the recording of Steve");
    }

    @Test
    void noteNeedsAPlayerOnlineWithARecording() {
        tester.server().join("Steve");

        assertThat(tester.run(moderator, "rook record note Ghost flew over the wall"))
                .isZero();
        assertThat(tester.run(moderator, "rook record note Steve flew over the wall"))
                .isZero();

        assertThat(moderator.messages())
                .containsExactly("♜ Rook » Ghost is not online", "♜ Rook » Steve is not being recorded");
    }

    private RecordingRequest waitsFor(String name) {
        WaitingRecordings.Waiting waiting = commands.recordings().waiting().waitingFor(name, 1_000);
        assertThat(waiting).isNotNull();
        return waiting.request();
    }
}
