/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.argument.type;

import ac.rook.plugin.staff.command.argument.CommandArgument;
import org.bukkit.Server;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record LeadingArgument<T>(CommandArgument<T> argument, CommandArgument<?> next) implements CommandArgument<T> {

    @Override
    public String name() {
        return argument.name();
    }

    @Override
    public boolean required() {
        return false;
    }

    @Override
    public LeadingArgument<T> optional() {
        return this;
    }

    @Override
    public Optional<T> parse(String word, Server server) {
        return argument.parse(word, server);
    }

    @Override
    public boolean passesOn(String word, Server server) {
        return next.parse(word, server).isPresent();
    }

    @Override
    public List<String> suggestions(Server server) {
        List<String> suggestions = new ArrayList<>(argument.suggestions(server));
        suggestions.addAll(next.suggestions(server));
        return suggestions;
    }
}
