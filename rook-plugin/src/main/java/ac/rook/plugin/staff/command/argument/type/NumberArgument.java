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

public record NumberArgument(
        String name, int min, int max, List<Integer> suggested, List<String> words, boolean required)
        implements CommandArgument<String> {

    public NumberArgument {
        suggested = List.copyOf(suggested);
        words = List.copyOf(words);
        for (int number : suggested) {
            if (number < min || number > max) {
                throw new IllegalArgumentException(name + " suggests " + number + ", outside " + min + " to " + max);
            }
        }
    }

    @Override
    public NumberArgument optional() {
        return new NumberArgument(name, min, max, suggested, words, false);
    }

    public NumberArgument or(String word) {
        List<String> added = new ArrayList<>(words);
        added.add(word);
        return new NumberArgument(name, min, max, suggested, added, required);
    }

    @Override
    public Optional<String> parse(String word, Server server) {
        if (words.contains(word)) {
            return Optional.of(word);
        }
        try {
            int number = Integer.parseInt(word);
            return number >= min && number <= max ? Optional.of(Integer.toString(number)) : Optional.empty();
        } catch (NumberFormatException notNumber) {
            return Optional.empty();
        }
    }

    @Override
    public List<String> suggestions(Server server) {
        List<String> suggestions = new ArrayList<>(words);
        suggested.forEach(number -> suggestions.add(Integer.toString(number)));
        return suggestions;
    }
}
