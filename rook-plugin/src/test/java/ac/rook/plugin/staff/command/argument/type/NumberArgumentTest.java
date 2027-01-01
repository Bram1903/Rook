/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.argument.type;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.CommandRegistry;
import ac.rook.plugin.staff.command.CommandTester;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.TestSender;
import ac.rook.plugin.staff.command.argument.Arguments;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NumberArgumentTest {

    private static final CommandInfo WAIT = CommandInfo.of("wait", "Waits")
            .argument(Arguments.number("seconds", 1, 60, 5, 30).or("never"))
            .argument(Arguments.number("repeats", 0, 3).optional());

    private final ConfigHolder config = new ConfigHolder(RookConfig.defaults(CheckRegistry.standard()));
    private final List<CommandCall> calls = new ArrayList<>();
    private final CommandTester tester =
            new CommandTester(new CommandRegistry(List.of(new RegisteredCommand(WAIT, calls::add))), config);
    private final TestSender waiter = TestSender.player("Waiter", "rook.command.wait");

    @Test
    void aNumberInRangeIsReadAsOne() {
        tester.run(waiter, "rook wait 60 3");

        assertThat(calls.getFirst().number("seconds")).isEqualTo(60);
        assertThat(calls.getFirst().number("repeats")).isEqualTo(3);
    }

    @Test
    void theWordInPlaceOfANumberIsReadAsTyped() {
        tester.run(waiter, "rook wait never");

        assertThat(calls.getFirst().text("seconds")).isEqualTo("never");
        assertThat(calls.getFirst().has("repeats")).isFalse();
    }

    @Test
    void aNumberOutOfRangeOrAnotherWordFails() {
        assertThat(tester.run(waiter, "rook wait 61")).isZero();
        assertThat(tester.run(waiter, "rook wait 0")).isZero();
        assertThat(tester.run(waiter, "rook wait soon")).isZero();

        assertThat(waiter.messages())
                .containsExactly(
                        "♜ Rook » Unknown seconds: 61",
                        "♜ Rook » Unknown seconds: 0",
                        "♜ Rook » Unknown seconds: soon");
        assertThat(calls).isEmpty();
    }

    @Test
    void suggestsItsWordsAndItsUsualNumbers() {
        assertThat(tester.suggestions(waiter, "rook wait ")).containsExactlyInAnyOrder("never", "5", "30");
    }

    @Test
    void aSuggestionOutOfRangeFails() {
        assertThatThrownBy(() -> Arguments.number("seconds", 1, 60, 90))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("seconds suggests 90, outside 1 to 60");
    }
}
