/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command;

import ac.rook.plugin.staff.command.argument.CommandArgument;
import lombok.Getter;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import java.util.function.Predicate;

public final class CommandInfo {

    private static final String PERMISSION = "rook.command.";

    @Getter
    private final List<String> path;

    @Getter
    private final String description;

    @Getter
    private final List<CommandArgument<?>> arguments;

    @Getter
    private final List<String> flags;

    private final boolean playersOnly;
    private final Predicate<CommandSender> allowed;

    private CommandInfo(
            List<String> path,
            String description,
            List<CommandArgument<?>> arguments,
            List<String> flags,
            boolean playersOnly,
            Predicate<CommandSender> allowed) {
        this.path = path;
        this.description = description;
        this.arguments = arguments;
        this.flags = flags;
        this.playersOnly = playersOnly;
        this.allowed = allowed;
    }

    public static CommandInfo of(String path, String description) {
        List<String> words = path.isEmpty() ? List.of() : List.of(path.split(" "));
        return new CommandInfo(
                words,
                description,
                List.of(),
                List.of(),
                false,
                sender -> words.isEmpty() || sender.hasPermission(PERMISSION + words.getFirst()));
    }

    public CommandInfo argument(CommandArgument<?> argument) {
        if (!arguments.isEmpty() && arguments.getLast().greedy()) {
            throw new IllegalArgumentException(
                    "No argument can follow " + arguments.getLast().name() + ", which reads the rest of the line");
        }
        if (argument.required() && !arguments.isEmpty() && !arguments.getLast().required()) {
            throw new IllegalArgumentException("Required argument " + argument.name() + " follows an optional one");
        }
        if (argument.greedy() && !flags.isEmpty()) {
            throw new IllegalArgumentException("Argument " + argument.name() + " would read the flags as text");
        }
        return new CommandInfo(path, description, added(arguments, argument), flags, playersOnly, allowed);
    }

    public CommandInfo flag(String flag) {
        if (!flag.startsWith("-")) {
            throw new IllegalArgumentException("Flag " + flag + " does not start with -");
        }
        if (!arguments.isEmpty() && arguments.getLast().greedy()) {
            throw new IllegalArgumentException("Argument " + arguments.getLast().name() + " would read " + flag);
        }
        return new CommandInfo(path, description, arguments, added(flags, flag), playersOnly, allowed);
    }

    public CommandInfo playerOnly() {
        return new CommandInfo(path, description, arguments, flags, true, allowed);
    }

    // instead of senders with the permission
    public CommandInfo allowing(Predicate<CommandSender> senders) {
        return new CommandInfo(path, description, arguments, flags, playersOnly, senders);
    }

    public boolean root() {
        return path.isEmpty();
    }

    public String permission() {
        if (root()) {
            throw new IllegalStateException("/rook alone has no permission");
        }
        return PERMISSION + path.getFirst();
    }

    public boolean allows(CommandSender sender) {
        if (playersOnly && !(sender instanceof Player)) {
            return false;
        }
        return allowed.test(sender);
    }

    public String usage() {
        StringJoiner usage = new StringJoiner(" ");
        path.forEach(usage::add);
        for (CommandArgument<?> argument : arguments) {
            usage.add(argument.required() ? "<" + argument.name() + ">" : "[" + argument.name() + "]");
        }
        flags.forEach(flag -> usage.add("[" + flag + "]"));
        return usage.toString();
    }

    @Override
    public String toString() {
        return "/rook " + usage();
    }

    private static <T> List<T> added(List<T> list, T element) {
        List<T> added = new ArrayList<>(list);
        added.add(element);
        return List.copyOf(added);
    }
}
