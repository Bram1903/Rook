/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.entry;

import ac.rook.protocol.data.Table;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class RegistryEntries<E extends RegistryEntry> {
    private final RegistryKey<E> key;
    private final Table table;
    private final Function<Identifier, E> entry;
    private final List<E> byNumber;
    private volatile @Nullable Map<E, Integer> numbers;

    public RegistryEntries(RegistryKey<E> key, Table table, Function<Identifier, E> entry) {
        List<E> byNumber = new ArrayList<>(table.size());
        for (int number = 0; number < table.size(); number++) {
            byNumber.add(entry.apply(Identifier.parse(table.entry(number))));
        }

        this.key = key;
        this.table = table;
        this.entry = entry;
        this.byNumber = List.copyOf(byNumber);
    }

    public RegistryKey<E> key() {
        return key;
    }

    public Table table() {
        return table;
    }

    public E entry(int number) {
        return byNumber.get(number);
    }

    public E entryOf(Identifier identifier) {
        E made = entry.apply(identifier);
        int number = numberOf(made);
        return number < 0 ? made : byNumber.get(number);
    }

    public int numberOf(Object entry) {
        Integer number = numbers().get(entry);
        return number == null ? -1 : number;
    }

    private Map<E, Integer> numbers() {
        Map<E, Integer> built = numbers;
        if (built == null) {
            synchronized (this) {
                built = numbers;
                if (built == null) {
                    built = buildNumbers();
                    numbers = built;
                }
            }
        }
        return built;
    }

    private Map<E, Integer> buildNumbers() {
        Map<E, Integer> built = HashMap.newHashMap(byNumber.size());
        for (int number = 0; number < byNumber.size(); number++) {
            built.put(byNumber.get(number), number);
        }
        return Map.copyOf(built);
    }
}
