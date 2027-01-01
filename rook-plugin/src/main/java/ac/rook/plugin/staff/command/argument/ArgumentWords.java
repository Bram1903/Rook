/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.argument;

import org.bukkit.Server;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ArgumentWords {

    private ArgumentWords() {}

    public static Map<String, String> byName(List<CommandArgument<?>> arguments, List<String> words, Server server) {
        Map<String, String> typed = new HashMap<>();
        int word = 0;
        for (int index = 0; index < arguments.size() && word < words.size(); index++) {
            CommandArgument<?> argument = arguments.get(index);
            boolean fewer = words.size() - word < arguments.size() - index;
            if (!fewer || !argument.passesOn(words.get(word), server)) {
                typed.put(argument.name(), words.get(word++));
            }
        }
        return typed;
    }
}
