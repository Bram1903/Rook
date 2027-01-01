/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.argument.type;

import ac.rook.plugin.staff.command.argument.CommandArgument;
import org.bukkit.Server;

import java.util.Optional;

public record TextArgument(String name, boolean required, boolean greedy) implements CommandArgument<String> {

    @Override
    public TextArgument optional() {
        return new TextArgument(name, false, greedy);
    }

    @Override
    public Optional<String> parse(String word, Server server) {
        return Optional.of(word);
    }
}
