/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.command.CommandText;
import ac.rook.plugin.recording.request.RecordingRequester;
import ac.rook.plugin.staff.command.argument.type.PlayerArgument;
import ac.rook.plugin.text.Placeholders;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.LongSupplier;

public final class CommandCall implements RecordingRequester {

    @Getter
    private final CommandSourceStack source;

    private final Map<String, Object> arguments;
    private final Set<String> flags;
    private final LongSupplier clock;
    private final CommandText text;

    public CommandCall(
            CommandSourceStack source,
            Map<String, Object> arguments,
            Set<String> flags,
            LongSupplier clock,
            CommandText text) {
        this.source = source;
        this.arguments = Map.copyOf(arguments);
        this.flags = Set.copyOf(flags);
        this.clock = clock;
        this.text = text;
    }

    public CommandSender sender() {
        return source.getSender();
    }

    @Override
    public String senderName() {
        return sender().getName();
    }

    public Player player() {
        if (!(sender() instanceof Player player)) {
            throw new IllegalStateException(senderName() + " is not a player");
        }
        return player;
    }

    public boolean has(String argument) {
        return arguments.containsKey(argument);
    }

    public String text(String argument) {
        return value(argument, String.class);
    }

    public int number(String argument) {
        return Integer.parseInt(text(argument));
    }

    public <E extends Enum<E>> E choice(String argument, E fallback) {
        return has(argument) ? value(argument, fallback.getDeclaringClass()) : fallback;
    }

    public String playerName(String argument) {
        return target(argument).name();
    }

    public Optional<Player> onlinePlayer(String argument) {
        return Optional.ofNullable(target(argument).online());
    }

    public Player player(String argument) {
        PlayerArgument.Target target = target(argument);
        Player online = target.online();
        if (online == null) {
            fail(text.notOnline(), "player", target.name());
        }
        return online;
    }

    public boolean flag(String flag) {
        return flags.contains(flag);
    }

    @Override
    public long nanos() {
        return clock.getAsLong();
    }

    @Override
    public void reply(Message message, String... placeholders) {
        reply(Placeholders.message(message, placeholders));
    }

    public void reply(Component message) {
        sender().sendMessage(message);
    }

    @Override
    public void fail(Message message, String... placeholders) {
        fail(Placeholders.message(message, placeholders));
    }

    public void fail(Component message) {
        throw new Failure(message);
    }

    private PlayerArgument.Target target(String argument) {
        return value(argument, PlayerArgument.Target.class);
    }

    private <T> T value(String argument, Class<T> type) {
        Object value = arguments.get(argument);
        if (value == null) {
            throw new IllegalArgumentException("No argument " + argument + " was typed");
        }
        return type.cast(value);
    }

    public static final class Failure extends RuntimeException {

        private final transient Component message;

        private Failure(Component message) {
            super(null, null, false, false);
            this.message = message;
        }

        public Component message() {
            return message;
        }
    }
}
