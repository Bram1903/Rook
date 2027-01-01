/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CommandPermissionsTest {

    @TempDir
    Path folder;

    private StandardCommands commands;

    @AfterEach
    void close() {
        commands.close();
    }

    @Test
    void eachCommandIsGuardedByThePermissionOfItsFirstWord() {
        commands = new StandardCommands(folder);
        Map<String, String> permissions = new LinkedHashMap<>();
        for (RegisteredCommand command : commands.registry().commands()) {
            if (!command.info().root()) {
                permissions.put(
                        String.join(" ", command.info().path()), command.info().permission());
            }
        }

        assertThat(permissions)
                .containsExactly(
                        Map.entry("gui", "rook.command.gui"),
                        Map.entry("profile", "rook.command.profile"),
                        Map.entry("alerts", "rook.command.alerts"),
                        Map.entry("alerts focus", "rook.command.alerts"),
                        Map.entry("verbose", "rook.command.verbose"),
                        Map.entry("mitigations", "rook.command.mitigations"),
                        Map.entry("mitigations show", "rook.command.mitigations"),
                        Map.entry("connection", "rook.command.connection"),
                        Map.entry("test", "rook.command.test"),
                        Map.entry("info", "rook.command.info"),
                        Map.entry("mods", "rook.command.mods"),
                        Map.entry("reload", "rook.command.reload"),
                        Map.entry("webhook test", "rook.command.webhook"),
                        Map.entry("record start", "rook.command.record"),
                        Map.entry("record shadow", "rook.command.record"),
                        Map.entry("record stop", "rook.command.record"),
                        Map.entry("record cancel", "rook.command.record"),
                        Map.entry("record note", "rook.command.record"),
                        Map.entry("record status", "rook.command.record"),
                        Map.entry("record list", "rook.command.record"),
                        Map.entry("record export", "rook.command.record"),
                        Map.entry("replay", "rook.command.replay"),
                        Map.entry("replay seek", "rook.command.replay"),
                        Map.entry("replay invite", "rook.command.replay"),
                        Map.entry("replay join", "rook.command.replay"),
                        Map.entry("replay hud", "rook.command.replay"),
                        Map.entry("replay chat", "rook.command.replay"),
                        Map.entry("replay mitigations", "rook.command.replay"),
                        Map.entry("replay leave", "rook.command.replay"),
                        Map.entry("debug lag", "rook.command.debug"),
                        Map.entry("debug monitor", "rook.command.debug"));
    }

    @Test
    void aSenderRunsOnlyTheCommandsOfTheirPermissions() {
        commands = new StandardCommands(folder);
        CommandTester tester = commands.tester();
        TestSender checker = TestSender.player("Checker", "rook.command.mods");
        TestSender recorder = TestSender.console("rook.command.record");
        TestSender nobody = TestSender.player("Nobody");

        assertThat(tester.run(checker, "rook")).isEqualTo(1);
        assertThat(tester.fails(checker, "rook reload")).isTrue();
        assertThat(tester.fails(checker, "rook alerts")).isTrue();
        assertThat(tester.fails(checker, "rook record list")).isTrue();
        assertThat(tester.run(recorder, "rook record status")).isEqualTo(1);
        assertThat(tester.fails(recorder, "rook reload")).isTrue();
        assertThat(tester.fails(nobody, "rook")).isTrue();
        assertThat(tester.fails(nobody, "rook reload")).isTrue();
    }

    @Test
    void alertsAreAPlayersAlone() {
        commands = new StandardCommands(folder);
        TestSender console = TestSender.console("rook.command.alerts", "rook.command.connection", "rook.command.test");

        assertThat(commands.tester().fails(console, "rook alerts")).isTrue();
        assertThat(commands.tester().fails(console, "rook connection")).isTrue();
        assertThat(commands.tester().fails(console, "rook test")).isTrue();
        assertThat(commands.tester().fails(console, "rook")).isTrue();
    }
}
