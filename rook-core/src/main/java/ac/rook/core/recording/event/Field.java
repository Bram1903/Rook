/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.event;

import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToLongFunction;

public sealed interface Field<E> {

    String name();

    FieldType type();

    static <E> Field<E> number(String name, ToLongFunction<E> value) {
        return new Number<>(name, value);
    }

    // in nanoseconds of the clock the packets are timed with
    static <E> Field<E> time(String name, ToLongFunction<E> value) {
        return new Time<>(name, value);
    }

    static <E> Field<E> decimal(String name, ToDoubleFunction<E> value) {
        return new Decimal<>(name, value);
    }

    static <E> Field<E> bool(String name, Predicate<E> value) {
        return new Bool<>(name, value);
    }

    static <E> Field<E> text(String name, Function<E, String> value) {
        return new Text<>(name, value);
    }

    static <E> Field<E> entries(String name, Function<E, Map<String, String>> value) {
        return new Entries<>(name, value);
    }

    record Number<E>(String name, ToLongFunction<E> value) implements Field<E> {

        @Override
        public FieldType type() {
            return FieldType.NUMBER;
        }
    }

    record Time<E>(String name, ToLongFunction<E> value) implements Field<E> {

        @Override
        public FieldType type() {
            return FieldType.TIME;
        }
    }

    record Decimal<E>(String name, ToDoubleFunction<E> value) implements Field<E> {

        @Override
        public FieldType type() {
            return FieldType.DECIMAL;
        }
    }

    record Bool<E>(String name, Predicate<E> value) implements Field<E> {

        @Override
        public FieldType type() {
            return FieldType.BOOL;
        }
    }

    record Text<E>(String name, Function<E, String> value) implements Field<E> {

        @Override
        public FieldType type() {
            return FieldType.TEXT;
        }
    }

    record Entries<E>(String name, Function<E, Map<String, String>> value) implements Field<E> {

        @Override
        public FieldType type() {
            return FieldType.ENTRIES;
        }
    }
}
