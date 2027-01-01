/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.info;

import ac.rook.plugin.staff.command.StandardCommands;
import ac.rook.plugin.staff.command.TestSender;
import ac.rook.plugin.text.BuildText;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class HelpCommandTest {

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
    void rookAloneIsOneMessageWithALineForEachCommandTheSenderMayRun() {
        TestSender console = TestSender.console("rook.command.reload", "rook.command.alerts");

        assertThat(commands.tester().run(console, "rook")).isEqualTo(1);

        assertThat(console.messages()).containsExactly("♜ Running Rook " + BuildText.current() + """
                         by Bram
                        /rook reload - Reload the configuration""");
    }

    @Test
    void theFormsOfACommandShareALine() {
        TestSender recorder = TestSender.player("Recorder", "rook.command.record");

        commands.tester().run(recorder, "rook");

        assertThat(recorder.messages())
                .singleElement()
                .asString()
                .endsWith("by Bram\n/rook record - Record players and manage recordings");
    }
}
