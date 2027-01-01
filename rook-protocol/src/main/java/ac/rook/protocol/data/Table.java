/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data;

import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public final class Table {
    private final int number;
    private final String name;
    private final String[] entries;
    private volatile @Nullable Map<String, Integer> numbers;

    public Table(int number, String name, String[] entries) {
        this.number = number;
        this.name = name;
        this.entries = entries;
    }

    public int number() {
        return number;
    }

    public String name() {
        return name;
    }

    public int size() {
        return entries.length;
    }

    public String entry(int number) {
        return entries[number];
    }

    public int numberOf(String entry) {
        Integer found = numbers().get(entry);
        return found == null ? -1 : found;
    }

    private Map<String, Integer> numbers() {
        Map<String, Integer> built = numbers;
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

    private Map<String, Integer> buildNumbers() {
        Map<String, Integer> built = HashMap.newHashMap(entries.length);
        for (int entry = 0; entry < entries.length; entry++) {
            if (built.putIfAbsent(entries[entry], entry) != null) {
                throw new IllegalStateException("Duplicate entry " + entries[entry] + " in table " + name);
            }
        }
        return Map.copyOf(built);
    }

    @Override
    public String toString() {
        return name;
    }
}
