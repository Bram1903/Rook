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

class LeadingArgumentTest {

    private static final NumberArgument SPEED =
            Arguments.number("speed", 1, 10, 2).optional();
    private static final CommandInfo PUSH = CommandInfo.of("push", "Pushes a player")
            .argument(Arguments.leading(Arguments.player("player"), SPEED))
            .argument(SPEED)
            .argument(Arguments.number("times", 1, 3).optional());

    private final ConfigHolder config = new ConfigHolder(RookConfig.defaults(CheckRegistry.standard()));
    private final List<CommandCall> calls = new ArrayList<>();
    private final CommandTester tester =
            new CommandTester(new CommandRegistry(List.of(new RegisteredCommand(PUSH, calls::add))), config);
    private final TestSender pusher = TestSender.player("Pusher", "rook.command.push");

    LeadingArgumentTest() {
        tester.server().join("Steve");
    }

    @Test
    void aWordTheNextArgumentTakesLeavesItOut() {
        tester.run(pusher, "rook push 4 2");

        CommandCall call = calls.getFirst();
        assertThat(call.has("player")).isFalse();
        assertThat(call.number("speed")).isEqualTo(4);
        assertThat(call.number("times")).isEqualTo(2);
    }

    @Test
    void aWordTheNextArgumentDoesNotTakeIsItsOwn() {
        tester.run(pusher, "rook push Steve 4");
        tester.run(pusher, "rook push Steve");

        assertThat(calls.get(0).playerName("player")).isEqualTo("Steve");
        assertThat(calls.get(0).number("speed")).isEqualTo(4);
        assertThat(calls.get(1).playerName("player")).isEqualTo("Steve");
        assertThat(calls.get(1).has("speed")).isFalse();
    }

    @Test
    void aWordForEveryArgumentGivesItsWordToEach() {
        tester.run(pusher, "rook push 4 5 2");

        CommandCall call = calls.getFirst();
        assertThat(call.playerName("player")).isEqualTo("4");
        assertThat(call.number("speed")).isEqualTo(5);
        assertThat(call.number("times")).isEqualTo(2);
    }

    @Test
    void suggestsItsOwnAndTheNextArgumentsWords() {
        assertThat(tester.suggestions(pusher, "rook push ")).containsExactlyInAnyOrder("Steve", "2");
        assertThat(PUSH.usage()).isEqualTo("push [player] [speed] [times]");
    }
}
