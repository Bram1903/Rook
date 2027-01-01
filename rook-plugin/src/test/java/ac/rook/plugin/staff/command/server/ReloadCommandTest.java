/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.server;

import ac.rook.plugin.staff.command.StandardCommands;
import ac.rook.plugin.staff.command.TestSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class ReloadCommandTest {

    private final TestSender console = TestSender.console("rook.command.reload");

    @TempDir
    Path folder;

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
    void appliesTheChangedFilesAndRepliesWithTheNewText() throws Exception {
        Files.writeString(
                folder.resolve("config.yml"),
                Files.readString(folder.resolve("config.yml")).replace("punish: false", "punish: true"));
        Files.writeString(folder.resolve("messages.yml"), """
                command:
                  reload:
                    done: "Reloaded"
                    changed: "<rk_key> <rk_before> <rk_after>"
                """);

        commands.reload(console, 4);

        assertThat(commands.config()
                        .current()
                        .messages()
                        .command()
                        .reload()
                        .done()
                        .text())
                .isEqualTo("Reloaded");
        assertThat(commands.config().current().violations().punish()).isTrue();
        assertThat(console.messages())
                .startsWith("Reloaded", "checks.punish false true")
                .hasSize(4);
    }

    @Test
    void aFileThatFailsToReadLeavesTheConfigAsItWas() throws Exception {
        Files.writeString(folder.resolve("config.yml"), "alerts: [");
        var before = commands.config().current();

        commands.reload(console, 1);

        assertThat(commands.config().current()).isSameAs(before);
        assertThat(console.messages()).singleElement().asString().startsWith("♜ Rook » Failed to reload: ");
    }
}
