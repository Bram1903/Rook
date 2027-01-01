/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.brigadier;

import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.CommandRegistry;
import ac.rook.plugin.staff.command.PluginCommand;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.argument.CommandArgument;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Server;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

public final class BrigadierCommands {

    private final CommandRegistry registry;
    private final Server server;
    private final CommandRunner runner;

    public BrigadierCommands(CommandRegistry registry, ConfigHolder config, Server server, LongSupplier clock) {
        this.registry = registry;
        this.server = server;
        this.runner = new CommandRunner(registry, config, server, clock);
    }

    public void register(JavaPlugin plugin) {
        plugin.getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS, event -> event.registrar().register(tree(), "Rook's commands"));
    }

    public LiteralCommandNode<CommandSourceStack> tree() {
        LiteralArgumentBuilder<CommandSourceStack> root = literal("rook", registry.build(), 0);
        Predicate<CommandSourceStack> mayRunCommand = root.getRequirement();
        root.requires(source -> mayRunCommand.test(source) || mayRunPluginCommand(source));
        registry.pluginCommands().forEach(command -> root.then(pluginLiteral(command)));
        return root.build();
    }

    private LiteralArgumentBuilder<CommandSourceStack> literal(String word, List<RegisteredCommand> under, int depth) {
        LiteralArgumentBuilder<CommandSourceStack> literal =
                Commands.literal(word).requires(mayRunAny(under));
        Map<String, List<RegisteredCommand>> deeper = new LinkedHashMap<>();
        for (RegisteredCommand command : under) {
            List<String> path = command.info().path();
            if (path.size() == depth) {
                arguments(literal, command);
            } else {
                deeper.computeIfAbsent(path.get(depth), _ -> new ArrayList<>()).add(command);
            }
        }
        deeper.forEach((next, below) -> literal.then(literal(next, below, depth + 1)));
        return literal;
    }

    private LiteralArgumentBuilder<CommandSourceStack> pluginLiteral(PluginCommand command) {
        LiteralArgumentBuilder<CommandSourceStack> literal =
                command.node().createBuilder().requires(source -> registry.allows(command, source));
        command.node().getChildren().forEach(literal::then);
        return literal;
    }

    private boolean mayRunPluginCommand(CommandSourceStack source) {
        return registry.pluginCommands().stream().anyMatch(command -> registry.allows(command, source));
    }

    private Predicate<CommandSourceStack> mayRunAny(List<RegisteredCommand> commands) {
        return source -> commands.stream()
                .anyMatch(command -> !command.info().root() && registry.allows(command, source.getSender()));
    }

    private void arguments(ArgumentBuilder<CommandSourceStack, ?> literal, RegisteredCommand command) {
        CommandInfo info = command.info();
        List<CommandArgument<?>> arguments = info.arguments();
        List<ArgumentBuilder<CommandSourceStack, ?>> nodes = new ArrayList<>();
        nodes.add(literal);
        arguments.forEach(argument -> nodes.add(argument(argument, command)));
        for (int index = 0; index < nodes.size(); index++) {
            if (index == arguments.size() || !arguments.get(index).required()) {
                executes(nodes.get(index), command, info.flags());
            }
        }
        // a node is built once it is added to the previous one, so the last is added first
        for (int index = nodes.size() - 1; index > 0; index--) {
            nodes.get(index - 1).then(nodes.get(index));
        }
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> argument(
            CommandArgument<?> argument, RegisteredCommand command) {
        return Commands.argument(
                        argument.name(),
                        argument.greedy() ? StringArgumentType.greedyString() : StringArgumentType.word())
                .requires(source -> registry.allows(command, source.getSender()))
                .suggests((_, builder) -> {
                    String typed = builder.getRemainingLowerCase();
                    argument.suggestions(server).stream()
                            .filter(suggestion -> matches(suggestion.toLowerCase(Locale.ROOT), typed))
                            .forEach(builder::suggest);
                    return builder.buildFuture();
                });
    }

    // SharedSuggestionProvider.matchesSubStr
    private static boolean matches(String suggestion, String typed) {
        return suggestion.startsWith(typed) || suggestion.contains("-" + typed);
    }

    private void executes(ArgumentBuilder<CommandSourceStack, ?> node, RegisteredCommand command, List<String> flags) {
        node.executes(context -> runner.run(context, command));
        for (String flag : flags) {
            LiteralArgumentBuilder<CommandSourceStack> literal = Commands.literal(flag);
            List<String> others = new ArrayList<>(flags);
            others.remove(flag);
            executes(literal, command, others);
            node.then(literal);
        }
    }
}
