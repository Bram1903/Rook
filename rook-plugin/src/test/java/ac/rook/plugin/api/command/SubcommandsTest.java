/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.command;

import ac.rook.api.RookRegistration;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.staff.command.CommandTester;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.TestSender;
import ac.rook.plugin.staff.command.info.HelpCommand;
import ac.rook.plugin.update.AvailableUpdate;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SubcommandsTest {

    private final ApiSession session = new ApiSession();
    private final TestPlugin matches = new TestPlugin("Matches");
    private final List<String> calls = new ArrayList<>();
    private final TestSender lister = TestSender.player("Lister", "matches.list");

    @Test
    void aSubcommandRunsThroughTheTreeWithItsArguments() {
        register("matches");
        CommandTester tester = new CommandTester(session.commands(), session.config());

        assertThat(tester.run(lister, "rook matches Steve")).isEqualTo(1);

        assertThat(calls).containsExactly("Lister looks up Steve");
    }

    @Test
    void onlyWhoItsNodeAllowsRunsIt() {
        register("matches");
        CommandTester tester = new CommandTester(session.commands(), session.config());

        assertThat(tester.fails(TestSender.player("Nobody", "rook.command.matches"), "rook matches Steve"))
                .isTrue();
        assertThat(calls).isEmpty();
    }

    @Test
    void rookAloneListsItWithItsDescriptionToWhoMayRunIt() {
        HelpCommand help = new HelpCommand(session.config(), session.commands(), new AvailableUpdate());
        session.commands().add(new RegisteredCommand(HelpCommand.INFO, help));
        register("matches");
        CommandTester tester = new CommandTester(session.commands(), session.config());

        assertThat(tester.run(lister, "rook")).isEqualTo(1);

        assertThat(lister.messages()).singleElement().asString().endsWith("\n/rook matches - Lists a player's matches");
        assertThat(tester.fails(TestSender.player("Nobody"), "rook")).isTrue();
    }

    @Test
    void aClosedSubcommandFailsAtOnce() {
        RookRegistration registration = register("matches");
        CommandTester tester = new CommandTester(session.commands(), session.config());

        registration.close();

        assertThat(tester.fails(lister, "rook matches Steve")).isTrue();
        assertThat(session.commandsSent()).isEqualTo(1);
    }

    @Test
    void aSubcommandLeavesWithItsPlugin() {
        register("matches");
        CommandTester tester = new CommandTester(session.commands(), session.config());

        session.disable(matches);

        assertThat(tester.fails(lister, "rook matches Steve")).isTrue();
        assertThat(session.commands().pluginCommands()).isEmpty();
    }

    @Test
    void aSubcommandAfterTheServerBuiltItsCommandsFails() {
        new CommandTester(session.commands(), session.config());

        assertThatThrownBy(() -> register("matches"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Failed to register /rook matches: the server has already built its commands");
    }

    @Test
    void aWordAnotherCommandHasFails() {
        register("matches");

        assertThatThrownBy(() -> register("matches"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("/rook matches is registered already");
    }

    private RookRegistration register(String word) {
        LiteralCommandNode<CommandSourceStack> node = Commands.literal(word)
                .requires(source -> source.getSender().hasPermission("matches.list"))
                .then(Commands.argument("player", StringArgumentType.word()).executes(context -> {
                    String sender = context.getSource().getSender().getName();
                    calls.add(sender + " looks up " + StringArgumentType.getString(context, "player"));
                    return 1;
                }))
                .build();
        return session.api().subcommands().register(matches.plugin(), node, "Lists a player's matches");
    }
}
