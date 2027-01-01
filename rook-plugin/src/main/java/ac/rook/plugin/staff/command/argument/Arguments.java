/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.argument;

import ac.rook.plugin.staff.command.argument.type.ChoiceArgument;
import ac.rook.plugin.staff.command.argument.type.LeadingArgument;
import ac.rook.plugin.staff.command.argument.type.NameArgument;
import ac.rook.plugin.staff.command.argument.type.NumberArgument;
import ac.rook.plugin.staff.command.argument.type.PlayerArgument;
import ac.rook.plugin.staff.command.argument.type.TextArgument;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;

public final class Arguments {

    private Arguments() {}

    public static PlayerArgument player(String name) {
        return new PlayerArgument(name, true);
    }

    public static TextArgument text(String name) {
        return new TextArgument(name, true, false);
    }

    public static TextArgument greedyText(String name) {
        return new TextArgument(name, true, true);
    }

    public static <E extends Enum<E>> ChoiceArgument<E> choice(String name, Class<E> type) {
        return new ChoiceArgument<>(name, type, true);
    }

    public static NameArgument oneOf(String name, Supplier<List<String>> names) {
        return new NameArgument(name, names, true);
    }

    public static NumberArgument number(String name, int min, int max, int... suggested) {
        return new NumberArgument(
                name, min, max, IntStream.of(suggested).boxed().toList(), List.of(), true);
    }

    public static <T> LeadingArgument<T> leading(CommandArgument<T> argument, CommandArgument<?> next) {
        return new LeadingArgument<>(argument, next);
    }
}
