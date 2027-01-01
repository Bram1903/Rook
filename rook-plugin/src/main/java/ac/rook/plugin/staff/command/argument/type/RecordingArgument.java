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

public record RecordingArgument(String name, Supplier<List<String>> newest) implements CommandArgument<String> {

    @Override
    public boolean required() {
        return true;
    }

    @Override
    public RecordingArgument optional() {
        throw new UnsupportedOperationException("A replay is always of one recording");
    }

    @Override
    public Optional<String> parse(String word, Server server) {
        return Optional.of(word);
    }

    @Override
    public List<String> suggestions(Server server) {
        return newest.get();
    }
}
