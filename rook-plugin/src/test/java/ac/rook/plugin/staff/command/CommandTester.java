/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command;

import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.staff.command.brigadier.BrigadierCommands;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import io.papermc.paper.command.brigadier.CommandSourceStack;

import java.lang.reflect.Proxy;
import java.util.List;

public final class CommandTester {

    private final TestServer server = new TestServer();
    private final CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
    private long nanos = 1_000;

    public CommandTester(CommandRegistry registry, ConfigHolder config) {
        dispatcher.getRoot().addChild(new BrigadierCommands(registry, config, server.server(), () -> nanos).tree());
    }

    public TestServer server() {
        return server;
    }

    public void advanceTo(long nanos) {
        this.nanos = nanos;
    }

    public int run(TestSender sender, String input) {
        try {
            return dispatcher.execute(input, source(sender));
        } catch (CommandSyntaxException failed) {
            throw new AssertionError("Failed to run " + input + ": " + failed.getMessage(), failed);
        }
    }

    public boolean fails(TestSender sender, String input) {
        try {
            dispatcher.execute(input, source(sender));
            return false;
        } catch (CommandSyntaxException failed) {
            return true;
        }
    }

    public List<String> suggestions(TestSender sender, String input) {
        return dispatcher.getCompletionSuggestions(dispatcher.parse(input, source(sender))).join().getList().stream()
                .map(Suggestion::getText)
                .toList();
    }

    private static CommandSourceStack source(TestSender sender) {
        return (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class},
                (_, method, _) -> method.getName().equals("getSender") ? sender.sender() : null);
    }
}
