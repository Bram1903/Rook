/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.argument;

import org.bukkit.Server;

import java.util.List;
import java.util.Optional;

public interface CommandArgument<T> {

    String name();

    boolean required();

    CommandArgument<T> optional();

    default boolean greedy() {
        return false;
    }

    Optional<T> parse(String word, Server server);

    default boolean passesOn(String word, Server server) {
        return false;
    }

    default List<String> suggestions(Server server) {
        return List.of();
    }
}
