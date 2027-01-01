/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.brigadier;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.CommandText;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.CommandRegistry;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.argument.ArgumentWords;
import ac.rook.plugin.staff.command.argument.CommandArgument;
import ac.rook.plugin.text.Placeholders;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

// runs a command with what the sender typed for it
final class CommandRunner {

    private final CommandRegistry registry;
    private final ConfigHolder config;
    private final Server server;
    private final LongSupplier clock;

    CommandRunner(CommandRegistry registry, ConfigHolder config, Server server, LongSupplier clock) {
        this.registry = registry;
        this.config = config;
        this.server = server;
        this.clock = clock;
    }

    int run(CommandContext<CommandSourceStack> context, RegisteredCommand command) throws CommandSyntaxException {
        CommandSender sender = context.getSource().getSender();
        CommandInfo info = command.info();
        // a player sees a word that two commands share if they may run one of them
        if (!registry.allows(command, sender)) {
            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS
                    .dispatcherUnknownCommand()
                    .create();
        }
        CommandText text = config.current().messages().command();
        Map<String, Object> values = values(context, info, sender, text);
        if (values == null) {
            return 0;
        }
        Set<String> flags = new HashSet<>(info.flags());
        flags.retainAll(TypedNodes.literals(context));
        return call(command, new CommandCall(context.getSource(), values, flags, clock, text));
    }

    private @Nullable Map<String, Object> values(
            CommandContext<CommandSourceStack> context, CommandInfo info, CommandSender sender, CommandText text) {
        Map<String, Object> values = new HashMap<>();
        Map<String, String> typed = ArgumentWords.byName(info.arguments(), TypedNodes.words(context), server);
        for (CommandArgument<?> argument : info.arguments()) {
            String word = typed.get(argument.name());
            if (word == null) {
                continue;
            }
            Object value = argument.parse(word, server).orElse(null);
            if (value == null) {
                sender.sendMessage(
                        Placeholders.message(text.unknownWord(), "argument", argument.name(), "value", word));
                return null;
            }
            values.put(argument.name(), value);
        }
        return values;
    }

    private static int call(RegisteredCommand command, CommandCall call) {
        try {
            command.command().run(call);
            return Command.SINGLE_SUCCESS;
        } catch (CommandCall.Failure failure) {
            call.sender().sendMessage(failure.message());
            return 0;
        }
    }
}
