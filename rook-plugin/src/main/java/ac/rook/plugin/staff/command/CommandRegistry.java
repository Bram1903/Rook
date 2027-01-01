/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import lombok.Getter;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class CommandRegistry {

    @Getter
    private volatile List<RegisteredCommand> commands = List.of();

    @Getter
    private volatile List<PluginCommand> pluginCommands = List.of();

    private boolean built;

    public CommandRegistry(List<RegisteredCommand> commands) {
        commands.forEach(this::add);
    }

    @SafeVarargs
    @SuppressWarnings("varargs")
    public static CommandRegistry of(List<RegisteredCommand>... groups) {
        return new CommandRegistry(Stream.of(groups).flatMap(List::stream).toList());
    }

    public boolean allows(RegisteredCommand command, CommandSender sender) {
        return commands.contains(command) && command.info().allows(sender);
    }

    public boolean allows(PluginCommand command, CommandSourceStack source) {
        return pluginCommands.contains(command) && command.node().canUse(source);
    }

    public synchronized void add(PluginCommand command) {
        if (built) {
            throw new IllegalStateException(
                    "Failed to register /rook " + command.word() + ": the server has already built its commands");
        }
        if (words().anyMatch(command.word()::equalsIgnoreCase)) {
            throw new IllegalArgumentException("/rook " + command.word() + " is registered already");
        }
        List<PluginCommand> added = new ArrayList<>(pluginCommands);
        added.add(command);
        pluginCommands = List.copyOf(added);
    }

    public synchronized void remove(PluginCommand command) {
        List<PluginCommand> left = new ArrayList<>(pluginCommands);
        left.remove(command);
        pluginCommands = List.copyOf(left);
    }

    public synchronized void add(RegisteredCommand command) {
        for (RegisteredCommand registered : commands) {
            if (registered.info().path().equals(command.info().path())) {
                throw new IllegalArgumentException("Two commands are registered as " + command.info());
            }
        }
        List<RegisteredCommand> added = new ArrayList<>(commands);
        added.add(command);
        commands = List.copyOf(added);
    }

    public synchronized List<RegisteredCommand> build() {
        built = true;
        return commands;
    }

    private Stream<String> words() {
        Stream<String> ofRook = commands.stream()
                .map(command -> command.info().path())
                .filter(path -> !path.isEmpty())
                .map(List::getFirst);
        return Stream.concat(ofRook, pluginCommands.stream().map(PluginCommand::word));
    }
}
