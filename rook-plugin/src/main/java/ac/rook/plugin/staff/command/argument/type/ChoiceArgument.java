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
import java.util.Locale;
import java.util.Optional;

public record ChoiceArgument<E extends Enum<E>>(String name, Class<E> type, boolean required)
        implements CommandArgument<E> {

    @Override
    public ChoiceArgument<E> optional() {
        return new ChoiceArgument<>(name, type, false);
    }

    @Override
    public Optional<E> parse(String word, Server server) {
        for (E constant : type.getEnumConstants()) {
            if (word(constant).equals(word)) {
                return Optional.of(constant);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<String> suggestions(Server server) {
        List<String> words = new ArrayList<>();
        for (E constant : type.getEnumConstants()) {
            words.add(word(constant));
        }
        return words;
    }

    private static String word(Enum<?> constant) {
        return constant.name().toLowerCase(Locale.ROOT);
    }
}
