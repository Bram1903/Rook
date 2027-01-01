/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.argument.type;

import ac.rook.plugin.staff.command.argument.CommandArgument;
import org.bukkit.Server;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public record NameArgument(String name, Supplier<List<String>> names, boolean required)
        implements CommandArgument<String> {

    @Override
    public NameArgument optional() {
        return new NameArgument(name, names, false);
    }

    @Override
    public Optional<String> parse(String word, Server server) {
        return names.get().contains(word) ? Optional.of(word) : Optional.empty();
    }

    @Override
    public List<String> suggestions(Server server) {
        return names.get();
    }
}
