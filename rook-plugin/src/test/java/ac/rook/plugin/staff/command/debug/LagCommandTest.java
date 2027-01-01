/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.debug;

import ac.rook.plugin.staff.command.CommandTester;
import ac.rook.plugin.staff.command.StandardCommands;
import ac.rook.plugin.staff.command.TestSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class LagCommandTest {

    @TempDir
    Path folder;

    private StandardCommands commands;
    private CommandTester tester;
    private TestSender moderator;
    private TestSender steve;

    @BeforeEach
    void start() {
        commands = new StandardCommands(folder);
        tester = commands.tester();
        moderator = tester.server().join("Moderator", "rook.command.debug");
        steve = tester.server().join("Steve");
    }

    @AfterEach
    void close() {
        commands.close();
    }

    @Test
    void lagAloneShowsTheSendersOwn() {
        tester.run(moderator, "rook debug lag");

        assertThat(moderator.messages()).containsExactly("♜ Rook » Moderator has no added lag");
    }

    @Test
    void aNumberSetsTheSendersOwnRoundTrip() {
        assertThat(tester.run(moderator, "rook debug lag 150")).isEqualTo(1);
        runTicks(moderator);
        tester.run(moderator, "rook debug lag");

        assertThat(moderator.messages())
                .containsExactly(
                        "♜ Rook » Added 150 ms of lag to Moderator (jitter: 0 ms)",
                        "♜ Rook » Moderator has 150 ms of added lag (jitter: 0 ms)");
    }

    @Test
    void aSecondNumberIsTheJitter() {
        tester.run(moderator, "rook debug lag 300 50");
        runTicks(moderator);
        tester.run(moderator, "rook debug lag");

        assertThat(moderator.messages())
                .containsExactly(
                        "♜ Rook » Added 300 ms of lag to Moderator (jitter: 50 ms)",
                        "♜ Rook » Moderator has 300 ms of added lag (jitter: 50 ms)");
    }

    @Test
    void offRemovesTheLag() {
        tester.run(moderator, "rook debug lag 100");
        runTicks(moderator);
        tester.run(moderator, "rook debug lag off");
        runTicks(moderator);
        tester.run(moderator, "rook debug lag");

        assertThat(moderator.messages())
                .containsExactly(
                        "♜ Rook » Added 100 ms of lag to Moderator (jitter: 0 ms)",
                        "♜ Rook » Removed the added lag from Moderator",
                        "♜ Rook » Moderator has no added lag");
    }

    @Test
    void aPlayerNamedFirstIsTheOneLagged() {
        tester.run(moderator, "rook debug lag Steve 200 20");
        runTicks(steve);
        tester.run(moderator, "rook debug lag Steve");
        tester.run(moderator, "rook debug lag");

        assertThat(moderator.messages())
                .containsExactly(
                        "♜ Rook » Added 200 ms of lag to Steve (jitter: 20 ms)",
                        "♜ Rook » Steve has 200 ms of added lag (jitter: 20 ms)",
                        "♜ Rook » Moderator has no added lag");
    }

    @Test
    void aPlayerNotOnlineIsNamed() {
        assertThat(tester.run(moderator, "rook debug lag Ghost 100")).isZero();

        assertThat(moderator.messages()).containsExactly("♜ Rook » Ghost is not online");
    }

    @Test
    void aNumberOutOfRangeFailsAndNothingSet() {
        assertThat(tester.run(moderator, "rook debug lag Steve 2001")).isZero();
        assertThat(tester.run(moderator, "rook debug lag Steve 0")).isZero();
        assertThat(tester.run(moderator, "rook debug lag Steve 100 1001")).isZero();
        runTicks(steve);
        tester.run(moderator, "rook debug lag Steve");

        assertThat(moderator.messages())
                .containsExactly(
                        "♜ Rook » Unknown milliseconds: 2001",
                        "♜ Rook » Unknown milliseconds: 0",
                        "♜ Rook » Unknown jitter: 1001",
                        "♜ Rook » Steve has no added lag");
    }

    @Test
    void theConsoleNamesThePlayerAsTheScriptsDo() {
        TestSender console = TestSender.console("rook.command.debug");

        tester.run(console, "rook debug lag Steve 250");
        runTicks(steve);
        tester.run(console, "rook debug lag Steve");
        tester.run(console, "rook debug lag Steve 250 30");
        runTicks(steve);
        tester.run(console, "rook debug lag Steve");
        tester.run(console, "rook debug lag Steve off");
        runTicks(steve);
        tester.run(console, "rook debug lag Steve");

        assertThat(console.messages())
                .containsExactly(
                        "♜ Rook » Added 250 ms of lag to Steve (jitter: 0 ms)",
                        "♜ Rook » Steve has 250 ms of added lag (jitter: 0 ms)",
                        "♜ Rook » Added 250 ms of lag to Steve (jitter: 30 ms)",
                        "♜ Rook » Steve has 250 ms of added lag (jitter: 30 ms)",
                        "♜ Rook » Removed the added lag from Steve",
                        "♜ Rook » Steve has no added lag");
    }

    @Test
    void theConsoleHasToNameAPlayer() {
        TestSender console = TestSender.console("rook.command.debug");

        assertThat(tester.run(console, "rook debug lag 100")).isZero();

        assertThat(console.messages()).containsExactly("♜ Rook » Specify a player");
    }

    @Test
    void lagFailsWithoutTheDebugPermission() {
        assertThat(tester.fails(steve, "rook debug lag 100")).isTrue();
    }

    @Test
    void suggestsThePlayersOffAndTheUsualValues() {
        assertThat(tester.suggestions(moderator, "rook debug lag "))
                .containsExactlyInAnyOrder("Moderator", "Steve", "off", "50", "100", "200", "300", "500", "1000");
        assertThat(tester.suggestions(moderator, "rook debug lag Steve 100 "))
                .containsExactlyInAnyOrder("0", "10", "25", "50", "100");
    }

    private void runTicks(TestSender player) {
        commands.channel(player.uniqueId()).runPendingTasks();
    }
}
