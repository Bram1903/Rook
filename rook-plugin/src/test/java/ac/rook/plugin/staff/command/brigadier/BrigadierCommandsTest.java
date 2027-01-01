/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.brigadier;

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

class BrigadierCommandsTest {

    private static final CommandInfo PAINT = CommandInfo.of("paint", "Paints a player")
            .argument(Arguments.player("player"))
            .argument(Arguments.choice("colour", Colour.class).optional())
            .flag("-loud");
    private static final CommandInfo SAY =
            CommandInfo.of("say", "Says something").argument(Arguments.greedyText("text"));
    private static final CommandInfo WAVE = CommandInfo.of("wave", "Waves").playerOnly();
    private static final CommandInfo FOCUS =
            CommandInfo.of("paint focus", "Shows one player").argument(Arguments.player("player"));
    private static final CommandInfo FAIL = CommandInfo.of("fail", "Always fails");
    private static final CommandInfo ROOT = CommandInfo.of("", "Lists the commands");

    private final ConfigHolder config = new ConfigHolder(RookConfig.defaults(CheckRegistry.standard()));
    private final List<CommandCall> calls = new ArrayList<>();
    private final CommandTester tester = new CommandTester(
            new CommandRegistry(List.of(
                    new RegisteredCommand(PAINT, calls::add),
                    new RegisteredCommand(SAY, calls::add),
                    new RegisteredCommand(WAVE, calls::add),
                    new RegisteredCommand(FOCUS, call -> {
                        String name = call.player("player").getName();
                        call.reply(
                                config.current().messages().command().alerts().focus(), "player", name);
                    }),
                    new RegisteredCommand(FAIL, call -> {
                        call.fail(config.current().messages().command().reload().failed(), "cause", "<red>no");
                        calls.add(call);
                    }),
                    new RegisteredCommand(ROOT, calls::add))),
            config);
    private final TestSender painter = TestSender.player(
            "Painter", "rook.command.paint", "rook.command.say", "rook.command.wave", "rook.command.fail");
    private final TestSender steve = tester.server().join("Steve");

    @Test
    void aCommandReadsEachArgumentByNameAndType() {
        assertThat(tester.run(painter, "rook paint steve dark_blue")).isEqualTo(1);

        CommandCall call = calls.getFirst();
        assertThat(call.senderName()).isEqualTo("Painter");
        assertThat(call.playerName("player")).isEqualTo("Steve");
        assertThat(call.player("player")).isSameAs(steve.player());
        assertThat(call.choice("colour", Colour.RED)).isEqualTo(Colour.DARK_BLUE);
        assertThat(call.flag("-loud")).isFalse();
    }

    @Test
    void aPlayerIsTakenByUuidAndAPlayerOfflineByTheNameTyped() {
        tester.run(painter, "rook paint " + steve.uniqueId());
        tester.run(painter, "rook paint Ghost");

        assertThat(calls.get(0).playerName("player")).isEqualTo("Steve");
        assertThat(calls.get(1).playerName("player")).isEqualTo("Ghost");
        assertThat(calls.get(1).onlinePlayer("player")).isEmpty();
    }

    @Test
    void anOptionalArgumentLeftOutIsItsDefault() {
        tester.run(painter, "rook paint Steve");

        assertThat(calls.getFirst().has("colour")).isFalse();
        assertThat(calls.getFirst().choice("colour", Colour.RED)).isEqualTo(Colour.RED);
    }

    @Test
    void aFlagIsSetWhereTypedAfterTheArguments() {
        tester.run(painter, "rook paint Steve -loud");
        tester.run(painter, "rook paint Steve red -loud");

        assertThat(calls.get(0).flag("-loud")).isTrue();
        assertThat(calls.get(1).flag("-loud")).isTrue();
        assertThat(calls.get(1).choice("colour", Colour.DARK_BLUE)).isEqualTo(Colour.RED);
    }

    @Test
    void greedyTextReadsTheRestOfTheLine() {
        tester.run(painter, "rook say hello there, Steve");

        assertThat(calls.getFirst().text("text")).isEqualTo("hello there, Steve");
    }

    @Test
    void theClockIsReadWhenTheCommandRuns() {
        tester.advanceTo(42);
        tester.run(painter, "rook paint Steve");

        assertThat(calls.getFirst().nanos()).isEqualTo(42);
    }

    @Test
    void aReplyFillsTheTemplateOfMessagesYml() {
        TestSender viewer = TestSender.player("Viewer", "rook.command.paint");

        tester.run(viewer, "rook paint focus Steve");

        assertThat(viewer.messages()).containsExactly("♜ Rook » Only showing alerts for Steve");
    }

    @Test
    void aFailureSendsItsMessageAndEndsTheCall() {
        assertThat(tester.run(painter, "rook fail")).isZero();

        assertThat(painter.messages()).containsExactly("♜ Rook » Failed to reload: <red>no");
        assertThat(calls).isEmpty();
    }

    @Test
    void aPlayerWhoIsNotOnlineFailsACommandThatNeedsThem() {
        TestSender viewer = TestSender.player("Viewer", "rook.command.paint");

        assertThat(tester.run(viewer, "rook paint focus Ghost")).isZero();

        assertThat(viewer.messages()).containsExactly("♜ Rook » Ghost is not online");
    }

    @Test
    void aWordAChoiceDoesNotTakeFailsAndTheCommandNotRun() {
        assertThat(tester.run(painter, "rook paint Steve green")).isZero();

        assertThat(painter.messages()).containsExactly("♜ Rook » Unknown colour: green");
        assertThat(calls).isEmpty();
    }

    @Test
    void argumentsSuggestWhoIsOnlineAndTheChoicesWithTheFlags() {
        tester.server().join("Alex");

        assertThat(tester.suggestions(painter, "rook paint ")).containsExactlyInAnyOrder("Steve", "Alex", "focus");
        assertThat(tester.suggestions(painter, "rook paint st")).containsExactly("Steve");
        assertThat(tester.suggestions(painter, "rook paint Steve "))
                .containsExactlyInAnyOrder("red", "dark_blue", "-loud");
    }

    @Test
    void aSenderSeesOnlyTheCommandsTheirPermissionsAllow() {
        TestSender sayer = TestSender.player("Sayer", "rook.command.say");

        assertThat(tester.fails(sayer, "rook paint Steve")).isTrue();
        assertThat(tester.fails(sayer, "rook wave")).isTrue();
        assertThat(tester.run(sayer, "rook say hi")).isEqualTo(1);
    }

    @Test
    void rookAloneIsHiddenFromASenderWhoMayRunNoCommand() {
        TestSender nobody = TestSender.player("Nobody");

        assertThat(tester.fails(nobody, "rook")).isTrue();
        assertThat(tester.run(painter, "rook")).isEqualTo(1);
        assertThat(calls).hasSize(1);
    }

    @Test
    void aPlayerOnlyCommandIsHiddenFromTheConsole() {
        TestSender console = TestSender.console("rook.command.wave", "rook.command.paint");

        assertThat(tester.fails(console, "rook wave")).isTrue();
        assertThat(tester.run(painter, "rook wave")).isEqualTo(1);
        assertThat(calls.getFirst().player()).isSameAs(painter.player());
    }

    @Test
    void aCommandIsShownWithItsArgumentsAndFlags() {
        assertThat(PAINT.usage()).isEqualTo("paint <player> [colour] [-loud]");
        assertThat(PAINT.permission()).isEqualTo("rook.command.paint");
        assertThat(FOCUS.permission()).isEqualTo("rook.command.paint");
    }

    enum Colour {
        RED,
        DARK_BLUE
    }
}
