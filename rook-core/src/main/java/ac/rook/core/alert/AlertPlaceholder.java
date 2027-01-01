/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.alert;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

public record AlertPlaceholder<A extends Alert>(String name, Function<A, String> value) {

    public static <A extends Alert> List<String> names(List<AlertPlaceholder<A>> placeholders) {
        return placeholders.stream().map(AlertPlaceholder::name).toList();
    }

    static <A extends Alert> Map<String, String> values(List<AlertPlaceholder<A>> placeholders, A alert) {
        Map<String, String> values = new LinkedHashMap<>();
        for (AlertPlaceholder<A> placeholder : placeholders) {
            values.put(placeholder.name(), placeholder.value().apply(alert));
        }
        return values;
    }

    @SafeVarargs
    @SuppressWarnings("varargs")
    static <A extends Alert> List<AlertPlaceholder<A>> join(
            List<AlertPlaceholder<A>> shared, AlertPlaceholder<A>... extra) {
        return Stream.concat(shared.stream(), Stream.of(extra)).toList();
    }
}
